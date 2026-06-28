package com.example.coursems.service.impl;

import com.example.coursems.dto.request.CreateLessonRequest;
import com.example.coursems.dto.request.UpdateLessonRequest;
import com.example.coursems.dto.response.LessonResponse;
import com.example.coursems.entity.Course;
import com.example.coursems.entity.Enrollment;
import com.example.coursems.entity.Lesson;
import com.example.coursems.entity.enums.EnrollmentStatus;
import com.example.coursems.entity.enums.Role;
import com.example.coursems.entity.User;
import com.example.coursems.exception.ConflictException;
import com.example.coursems.exception.ForbiddenException;
import com.example.coursems.exception.ResourceNotFoundException;
import com.example.coursems.mapper.LessonMapper;
import com.example.coursems.repository.CourseRepository;
import com.example.coursems.repository.EnrollmentRepository;
import com.example.coursems.repository.LessonProgressRepository;
import com.example.coursems.repository.LessonRepository;
import com.example.coursems.service.LessonService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class LessonServiceImpl implements LessonService {

    private final LessonRepository lessonRepository;
    private final CourseRepository courseRepository;
    private final EnrollmentRepository enrollmentRepository;
    private final LessonProgressRepository lessonProgressRepository;
    private final LessonMapper lessonMapper;

    @Override
    @Transactional(readOnly = true)
    public List<LessonResponse> getLessonsByCourse(Long courseId, User currentUser) {
        Course course = courseRepository.findById(courseId)
                .orElseThrow(() -> new ResourceNotFoundException("Khóa học với ID " + courseId + " không tồn tại"));
        
        List<Lesson> lessons;
        if (currentUser.getRole() == Role.ADMIN || 
           (currentUser.getRole() == Role.TEACHER && course.getTeacher().getId().equals(currentUser.getId()))) {
            lessons = lessonRepository.findByCourseIdOrderByOrderIndex(courseId);
        } else {
            lessons = lessonRepository.findByCourseIdAndIsPublishedTrueOrderByOrderIndex(courseId);
        }

        List<LessonResponse> responses = lessons.stream().map(lessonMapper::toResponse).collect(Collectors.toList());

        if (currentUser.getRole() == Role.STUDENT) {
            enrollmentRepository.findByStudentIdAndCourseId(currentUser.getId(), courseId)
                    .ifPresent(enrollment -> {
                        List<com.example.coursems.entity.LessonProgress> progressList = 
                                lessonProgressRepository.findByEnrollmentId(enrollment.getId());
                        
                        java.util.Map<Long, Boolean> progressMap = progressList.stream()
                                .collect(Collectors.toMap(
                                        p -> p.getLesson().getId(),
                                        com.example.coursems.entity.LessonProgress::getIsCompleted
                                ));

                        for (LessonResponse response : responses) {
                            response.setIsCompleted(progressMap.getOrDefault(response.getId(), false));
                        }
                    });
        }

        return responses;
    }

    @Override
    @Transactional(readOnly = true)
    public LessonResponse getLessonById(Long lessonId) {
        Lesson lesson = lessonRepository.findById(lessonId)
                .orElseThrow(() -> new ResourceNotFoundException("Bài học với ID " + lessonId + " không tồn tại"));
        if (!lesson.getIsPublished()) {
            throw new ForbiddenException("Bài học này chưa được công bố");
        }
        return lessonMapper.toResponse(lesson);
    }

    @Override
    @Transactional
    public LessonResponse createLesson(Long courseId, CreateLessonRequest request, Long currentUserId, String currentUserRole) {
        Course course = courseRepository.findById(courseId)
                .orElseThrow(() -> new ResourceNotFoundException("Khóa học với ID " + courseId + " không tồn tại"));

        // TEACHER chỉ được thêm bài học vào khóa học mình phụ trách
        if ("TEACHER".equals(currentUserRole) && !course.getTeacher().getId().equals(currentUserId)) {
            throw new ForbiddenException("Giảng viên chỉ được thêm bài học vào khóa học mình phụ trách");
        }

        // Kiểm tra trùng order_index trong cùng khóa học
        if (lessonRepository.existsByCourseIdAndOrderIndex(courseId, request.getOrderIndex())) {
            throw new ConflictException(
                    "Thứ tự bài học " + request.getOrderIndex() + " đã tồn tại trong khóa học này. Vui lòng chọn thứ tự khác.");
        }

        Lesson lesson = Lesson.builder()
                .course(course)
                .title(request.getTitle())
                .contentUrl(request.getContentUrl())
                .textContent(request.getTextContent())
                .orderIndex(request.getOrderIndex())
                .isPublished(false)
                .build();

        return lessonMapper.toResponse(lessonRepository.save(lesson));
    }

    @Override
    @Transactional
    public LessonResponse updateLesson(Long lessonId, UpdateLessonRequest request, Long currentUserId, String currentUserRole) {
        Lesson lesson = lessonRepository.findById(lessonId)
                .orElseThrow(() -> new ResourceNotFoundException("Bài học với ID " + lessonId + " không tồn tại"));

        if ("TEACHER".equals(currentUserRole) && !lesson.getCourse().getTeacher().getId().equals(currentUserId)) {
            throw new ForbiddenException("Giảng viên chỉ được cập nhật bài học trong khóa học mình phụ trách");
        }

        if (request.getTitle() != null) lesson.setTitle(request.getTitle());
        if (request.getContentUrl() != null) lesson.setContentUrl(request.getContentUrl());
        if (request.getTextContent() != null) lesson.setTextContent(request.getTextContent());

        // Kiểm tra trùng order_index khi cập nhật (ngoại trừ chính lesson đang sửa)
        if (request.getOrderIndex() != null && !request.getOrderIndex().equals(lesson.getOrderIndex())) {
            if (lessonRepository.existsByCourseIdAndOrderIndexAndIdNot(
                    lesson.getCourse().getId(), request.getOrderIndex(), lessonId)) {
                throw new ConflictException(
                        "Thứ tự bài học " + request.getOrderIndex() + " đã tồn tại trong khóa học này. Vui lòng chọn thứ tự khác.");
            }
            lesson.setOrderIndex(request.getOrderIndex());
        }

        return lessonMapper.toResponse(lessonRepository.save(lesson));
    }

    @Override
    @Transactional
    public LessonResponse publishLesson(Long lessonId, Boolean isPublished, Long currentUserId, String currentUserRole) {
        Lesson lesson = lessonRepository.findById(lessonId)
                .orElseThrow(() -> new ResourceNotFoundException("Bài học với ID " + lessonId + " không tồn tại"));

        if ("TEACHER".equals(currentUserRole) && !lesson.getCourse().getTeacher().getId().equals(currentUserId)) {
            throw new ForbiddenException("Giảng viên chỉ được thay đổi trạng thái bài học trong khóa học mình phụ trách");
        }

        boolean wasPublished = lesson.getIsPublished();
        lesson.setIsPublished(isPublished);
        Lesson savedLesson = lessonRepository.save(lesson);

        // Nếu unpublish một bài học đã từng là published →
        // tính lại progressPercentage cho tất cả enrollments của khóa học
        if (wasPublished && !isPublished) {
            recalculateProgressForAllEnrollments(lesson.getCourse().getId());
        }

        return lessonMapper.toResponse(savedLesson);
    }

    @Override
    @Transactional
    public void deleteLesson(Long lessonId, Long currentUserId, String currentUserRole) {
        Lesson lesson = lessonRepository.findById(lessonId)
                .orElseThrow(() -> new ResourceNotFoundException("Bài học với ID " + lessonId + " không tồn tại"));

        if ("TEACHER".equals(currentUserRole) && !lesson.getCourse().getTeacher().getId().equals(currentUserId)) {
            throw new ForbiddenException("Giảng viên chỉ được xóa bài học trong khóa học mình phụ trách");
        }

        Long courseId = lesson.getCourse().getId();
        boolean wasPublished = lesson.getIsPublished();

        // Xóa tất cả lesson_progress liên quan trước
        lessonProgressRepository.deleteByLessonId(lessonId);
        lessonRepository.deleteById(lessonId);

        // Nếu bài học đã được công bố, cần tính lại progress của tất cả enrollments
        if (wasPublished) {
            recalculateProgressForAllEnrollments(courseId);
        }
    }

    /**
     * BUG FIX: Kiểm tra is_published trước khi trả về preview.
     * Chỉ trả về đoạn trích ngắn (200 ký tự đầu) của text_content.
     */
    @Override
    @Transactional(readOnly = true)
    public LessonResponse getContentPreview(Long lessonId) {
        Lesson lesson = lessonRepository.findById(lessonId)
                .orElseThrow(() -> new ResourceNotFoundException("Bài học với ID " + lessonId + " không tồn tại"));

        // BUG FIX: kiểm tra trạng thái xuất bản
        if (!lesson.getIsPublished()) {
            throw new ForbiddenException("Bài học này chưa được công bố, không thể xem trước");
        }

        LessonResponse response = lessonMapper.toResponse(lesson);
        // Cắt text content thành đoạn xem trước ngắn (200 ký tự)
        if (response.getTextContent() != null && response.getTextContent().length() > 200) {
            response.setTextContent(response.getTextContent().substring(0, 200) + "...");
        }
        // Không trả về content_url đầy đủ trong preview
        response.setContentUrl(null);
        return response;
    }

    /**
     * Tính lại tiến độ cho tất cả Enrollment của một khóa học.
     * Gọi khi: unpublish lesson, xóa lesson đã published.
     *
     * Logic: % tiến độ = (số bài PUBLISHED đã hoàn thành) / (tổng số bài PUBLISHED) * 100
     */
    private void recalculateProgressForAllEnrollments(Long courseId) {
        long totalPublishedLessons = lessonRepository.countByCourseIdAndIsPublishedTrue(courseId);

        List<Enrollment> enrollments = enrollmentRepository.findByCourseId(courseId);
        for (Enrollment enrollment : enrollments) {
            if (enrollment.getStatus() == EnrollmentStatus.COMPLETED) {
                continue; // Không thay đổi tiến độ của enrollment đã hoàn thành
            }

            BigDecimal newProgress;
            if (totalPublishedLessons == 0) {
                newProgress = BigDecimal.ZERO;
            } else {
                long completedCount = lessonProgressRepository
                        .countByEnrollmentIdAndIsCompletedTrueAndLessonIsPublishedTrue(enrollment.getId());
                newProgress = BigDecimal.valueOf(completedCount)
                        .divide(BigDecimal.valueOf(totalPublishedLessons), 2, RoundingMode.HALF_UP)
                        .multiply(BigDecimal.valueOf(100));
            }

            enrollment.setProgressPercentage(newProgress);
            enrollmentRepository.save(enrollment);
        }
    }
}
