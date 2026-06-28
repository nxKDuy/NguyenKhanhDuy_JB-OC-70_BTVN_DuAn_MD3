package com.example.coursems.service.impl;

import com.example.coursems.dto.request.CreateCourseRequest;
import com.example.coursems.dto.request.UpdateCourseRequest;
import com.example.coursems.dto.request.UpdateCourseStatusRequest;
import com.example.coursems.dto.response.CourseResponse;
import com.example.coursems.dto.response.PagedResponse;
import com.example.coursems.entity.Course;
import com.example.coursems.entity.User;
import com.example.coursems.entity.enums.CourseStatus;
import com.example.coursems.entity.enums.EnrollmentStatus;
import com.example.coursems.entity.enums.Role;
import com.example.coursems.exception.ConflictException;
import com.example.coursems.exception.ForbiddenException;
import com.example.coursems.exception.ResourceNotFoundException;
import com.example.coursems.mapper.CourseMapper;
import com.example.coursems.repository.CourseRepository;
import com.example.coursems.repository.EnrollmentRepository;
import com.example.coursems.repository.LessonRepository;
import com.example.coursems.repository.UserRepository;
import com.example.coursems.service.CourseService;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class CourseServiceImpl implements CourseService {

    private final CourseRepository courseRepository;
    private final UserRepository userRepository;
    private final EnrollmentRepository enrollmentRepository;
    private final LessonRepository lessonRepository;
    private final CourseMapper courseMapper;

    @Override
    @Transactional(readOnly = true)
    public PagedResponse<CourseResponse> getCourses(CourseStatus status, Long teacherId, String search,
                                                     int page, int size, Role currentUserRole) {
        Pageable pageable = PageRequest.of(page, size, Sort.by("createdAt").descending());

        // Non-admins chỉ thấy được khóa học PUBLISHED
        if (currentUserRole != Role.ADMIN) {
            status = CourseStatus.PUBLISHED;
        }

        if (search == null) {
            search = "";
        }

        Page<Course> coursePage = courseRepository.findByFilters(status, teacherId, search, pageable);

        return PagedResponse.<CourseResponse>builder()
                .items(coursePage.getContent().stream().map(courseMapper::toResponse).collect(Collectors.toList()))
                .pagination(PagedResponse.PaginationInfo.builder()
                        .currentPage(page + 1)
                        .pageSize(size)
                        .totalPages(coursePage.getTotalPages())
                        .totalItems(coursePage.getTotalElements())
                        .build())
                .build();
    }

    @Override
    @Transactional(readOnly = true)
    public CourseResponse getCourseById(Long id) {
        Course course = courseRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Khóa học với ID " + id + " không tồn tại"));
        return courseMapper.toResponseWithPublishedLessons(course);
    }

    @Override
    @Transactional
    public CourseResponse createCourse(CreateCourseRequest request) {
        User teacher = userRepository.findById(request.getTeacherId())
                .orElseThrow(() -> new ResourceNotFoundException("Giảng viên với ID " + request.getTeacherId() + " không tồn tại"));

        if (teacher.getRole() != Role.TEACHER) {
            throw new ForbiddenException("Người dùng với ID " + request.getTeacherId() + " không phải TEACHER");
        }

        // Kiểm tra giảng viên có đang bị vô hiệu hóa không
        if (!teacher.getIsActive()) {
            throw new ForbiddenException("Giảng viên với ID " + request.getTeacherId() + " đang bị vô hiệu hóa, không thể gán làm phụ trách");
        }

        Course course = Course.builder()
                .title(request.getTitle())
                .description(request.getDescription())
                .teacher(teacher)
                .price(request.getPrice())
                .durationHours(request.getDurationHours())
                .status(CourseStatus.DRAFT)
                .build();

        return courseMapper.toResponse(courseRepository.save(course));
    }

    @Override
    @Transactional
    public CourseResponse updateCourse(Long id, UpdateCourseRequest request) {
        Course course = courseRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Khóa học với ID " + id + " không tồn tại"));

        if (request.getTitle() != null) course.setTitle(request.getTitle());
        if (request.getDescription() != null) course.setDescription(request.getDescription());
        if (request.getPrice() != null) course.setPrice(request.getPrice());
        if (request.getDurationHours() != null) course.setDurationHours(request.getDurationHours());
        if (request.getTeacherId() != null) {
            User teacher = userRepository.findById(request.getTeacherId())
                    .orElseThrow(() -> new ResourceNotFoundException("Giảng viên không tồn tại"));
            if (teacher.getRole() != Role.TEACHER) {
                throw new ForbiddenException("Người dùng này không phải TEACHER");
            }
            if (!teacher.getIsActive()) {
                throw new ForbiddenException("Giảng viên này đang bị vô hiệu hóa, không thể gán làm phụ trách");
            }
            course.setTeacher(teacher);
        }

        return courseMapper.toResponse(courseRepository.save(course));
    }

    @Override
    @Transactional
    public CourseResponse updateCourseStatus(Long id, UpdateCourseStatusRequest request) {
        Course course = courseRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Khóa học với ID " + id + " không tồn tại"));

        CourseStatus currentStatus = course.getStatus();
        CourseStatus newStatus = request.getStatus();

        // Nếu không thay đổi thì bỏ qua
        if (currentStatus == newStatus) {
            return courseMapper.toResponse(course);
        }

        validateStatusTransition(course, currentStatus, newStatus);

        course.setStatus(newStatus);
        return courseMapper.toResponse(courseRepository.save(course));
    }

    /**
     * Kiểm tra tính hợp lệ của việc chuyển đổi trạng thái khóa học.
     *
     * <p>Luật chuyển đổi trạng thái (State Machine):
     * <ul>
     *   <li>DRAFT → PUBLISHED: hợp lệ, nhưng phải có ít nhất 1 bài học PUBLISHED</li>
     *   <li>DRAFT → ARCHIVED: KHÔNG hợp lệ (bài chưa công bố thì không được lưu trữ)</li>
     *   <li>PUBLISHED → ARCHIVED: hợp lệ (lưu trữ, học viên đang học vẫn giữ tiến độ)</li>
     *   <li>PUBLISHED → DRAFT: KHÔNG hợp lệ nếu đang có học viên ENROLLED</li>
     *   <li>ARCHIVED → PUBLISHED: hợp lệ (tái kích hoạt)</li>
     *   <li>ARCHIVED → DRAFT: KHÔNG hợp lệ</li>
     * </ul>
     */
    private void validateStatusTransition(Course course, CourseStatus from, CourseStatus to) {
        switch (from) {
            case DRAFT -> {
                if (to == CourseStatus.ARCHIVED) {
                    throw new ConflictException(
                            "Không thể chuyển trạng thái từ DRAFT sang ARCHIVED. Hãy PUBLISH khóa học trước.");
                }
                if (to == CourseStatus.PUBLISHED) {
                    // Phải có ít nhất 1 bài học được công bố
                    long publishedLessonCount = lessonRepository.countByCourseIdAndIsPublishedTrue(course.getId());
                    if (publishedLessonCount == 0) {
                        throw new ConflictException(
                                "Không thể công bố khóa học khi chưa có bài học nào được công bố (is_published = true).");
                    }
                }
            }
            case PUBLISHED -> {
                if (to == CourseStatus.DRAFT) {
                    // Không cho kéo về DRAFT nếu đang có học viên đang học
                    boolean hasActiveEnrollments = enrollmentRepository.existsByCourseIdAndStatus(
                            course.getId(), EnrollmentStatus.ENROLLED);
                    if (hasActiveEnrollments) {
                        throw new ConflictException(
                                "Không thể chuyển khóa học về DRAFT khi đang có học viên đang theo học. " +
                                "Hãy chuyển sang ARCHIVED nếu muốn ngừng nhận đăng ký mới.");
                    }
                }
                // PUBLISHED → ARCHIVED: luôn cho phép
            }
            case ARCHIVED -> {
                if (to == CourseStatus.DRAFT) {
                    throw new ConflictException(
                            "Không thể chuyển trạng thái từ ARCHIVED về DRAFT. Chỉ có thể tái kích hoạt về PUBLISHED.");
                }
                // ARCHIVED → PUBLISHED: luôn cho phép (tái kích hoạt)
            }
        }
    }

    @Override
    @Transactional
    public void deleteCourse(Long id) {
        Course course = courseRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Khóa học với ID " + id + " không tồn tại"));

        // Không cho xóa khóa học khi đang có học viên ENROLLED
        boolean hasActiveEnrollments = enrollmentRepository.existsByCourseIdAndStatus(
                id, EnrollmentStatus.ENROLLED);
        if (hasActiveEnrollments) {
            throw new ConflictException(
                    "Không thể xóa khóa học khi đang có học viên theo học. " +
                    "Hãy chuyển khóa học sang ARCHIVED trước.");
        }

        // Xóa khóa học (cascade sẽ xóa Lessons, LessonProgress, Enrollments)
        courseRepository.deleteById(id);
    }
}
