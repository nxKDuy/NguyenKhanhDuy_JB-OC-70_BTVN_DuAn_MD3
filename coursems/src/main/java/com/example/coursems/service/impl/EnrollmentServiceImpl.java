package com.example.coursems.service.impl;

import com.example.coursems.dto.request.EnrollmentRequest;
import com.example.coursems.dto.response.EnrollmentResponse;
import com.example.coursems.entity.*;
import com.example.coursems.entity.enums.CourseStatus;
import com.example.coursems.entity.enums.EnrollmentStatus;
import com.example.coursems.entity.enums.Role;
import com.example.coursems.exception.ConflictException;
import com.example.coursems.exception.ForbiddenException;
import com.example.coursems.exception.ResourceNotFoundException;
import com.example.coursems.mapper.EnrollmentMapper;
import com.example.coursems.repository.*;
import com.example.coursems.service.EnrollmentService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.util.List;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class EnrollmentServiceImpl implements EnrollmentService {

    private final EnrollmentRepository enrollmentRepository;
    private final CourseRepository courseRepository;
    private final UserRepository userRepository;
    private final LessonRepository lessonRepository;
    private final LessonProgressRepository lessonProgressRepository;
    private final EnrollmentMapper enrollmentMapper;

    @Override
    @Transactional(readOnly = true)
    public List<EnrollmentResponse> getMyEnrollments(Long studentId) {
        return enrollmentRepository.findByStudentIdOrderByEnrollmentDateDesc(studentId)
                .stream().map(enrollmentMapper::toResponse).collect(Collectors.toList());
    }

    @Override
    @Transactional
    public EnrollmentResponse enrollCourse(EnrollmentRequest request, Long studentId) {
        // BUG FIX: Kiểm tra vai trò STUDENT ở tầng Service
        User student = userRepository.findById(studentId)
                .orElseThrow(() -> new ResourceNotFoundException("Người dùng không tồn tại"));

        if (student.getRole() != Role.STUDENT) {
            throw new ForbiddenException("Chỉ học viên (STUDENT) mới được đăng ký khóa học");
        }

        Course course = courseRepository.findById(request.getCourseId())
                .orElseThrow(() -> new ResourceNotFoundException("Khóa học với ID " + request.getCourseId() + " không tồn tại"));

        // Chỉ cho phép đăng ký khóa học đang PUBLISHED
        if (course.getStatus() != CourseStatus.PUBLISHED) {
            throw new ForbiddenException("Khóa học này chưa được công bố hoặc đã bị lưu trữ, không thể đăng ký");
        }

        // Kiểm tra enrollment hiện tại
        return enrollmentRepository.findByStudentIdAndCourseId(studentId, request.getCourseId())
                .map(existingEnrollment -> {
                    switch (existingEnrollment.getStatus()) {
                        case ENROLLED -> throw new ConflictException("Bạn đã đăng ký khóa học này rồi và đang theo học");
                        case COMPLETED -> throw new ConflictException("Bạn đã hoàn thành khóa học này");
                        case DROPPED -> {
                            // Cho phép đăng ký lại khi đã DROPPED: reset tiến độ
                            existingEnrollment.setStatus(EnrollmentStatus.ENROLLED);
                            existingEnrollment.setProgressPercentage(BigDecimal.ZERO);
                            existingEnrollment.setCompletionDate(null);
                            // Xóa toàn bộ lesson progress cũ để bắt đầu lại từ đầu
                            lessonProgressRepository.deleteByEnrollmentId(existingEnrollment.getId());
                            return enrollmentMapper.toResponse(enrollmentRepository.save(existingEnrollment));
                        }
                        default -> throw new ConflictException("Không thể đăng ký lại khóa học này");
                    }
                })
                .orElseGet(() -> {
                    // Đăng ký mới
                    Enrollment enrollment = Enrollment.builder()
                            .student(student)
                            .course(course)
                            .status(EnrollmentStatus.ENROLLED)
                            .progressPercentage(BigDecimal.ZERO)
                            .build();
                    return enrollmentMapper.toResponse(enrollmentRepository.save(enrollment));
                });
    }

    @Override
    @Transactional(readOnly = true)
    public EnrollmentResponse getEnrollmentById(Long enrollmentId, Long studentId) {
        Enrollment enrollment = enrollmentRepository.findByIdAndStudentId(enrollmentId, studentId)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy đăng ký với ID " + enrollmentId));
        return enrollmentMapper.toResponse(enrollment);
    }

    @Override
    @Transactional
    public EnrollmentResponse completeLesson(Long enrollmentId, Long lessonId, Long studentId) {
        Enrollment enrollment = enrollmentRepository.findByIdAndStudentId(enrollmentId, studentId)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy đăng ký với ID " + enrollmentId));

        // Không thể đánh dấu hoàn thành nếu enrollment đã DROPPED
        if (enrollment.getStatus() == EnrollmentStatus.DROPPED) {
            throw new ForbiddenException("Bạn đã rời khỏi khóa học này, không thể cập nhật tiến độ");
        }

        Lesson lesson = lessonRepository.findById(lessonId)
                .orElseThrow(() -> new ResourceNotFoundException("Bài học với ID " + lessonId + " không tồn tại"));

        // Bài học phải thuộc khóa học đã đăng ký
        if (!lesson.getCourse().getId().equals(enrollment.getCourse().getId())) {
            throw new ForbiddenException("Bài học này không thuộc khóa học bạn đã đăng ký");
        }

        // Bài học phải là PUBLISHED mới được đánh dấu hoàn thành
        if (!lesson.getIsPublished()) {
            throw new ForbiddenException("Bài học này chưa được công bố, không thể đánh dấu hoàn thành");
        }

        // Cập nhật hoặc tạo mới lesson progress
        LessonProgress progress = lessonProgressRepository
                .findByEnrollmentIdAndLessonId(enrollmentId, lessonId)
                .orElseGet(() -> LessonProgress.builder()
                        .enrollment(enrollment)
                        .lesson(lesson)
                        .isCompleted(false)
                        .build());

        if (!progress.getIsCompleted()) {
            progress.setIsCompleted(true);
            progress.setCompletedAt(LocalDateTime.now());
            lessonProgressRepository.save(progress);

            // Tính lại tiến độ dựa trên số bài PUBLISHED đã hoàn thành
            long totalPublishedLessons = lessonRepository.countByCourseIdAndIsPublishedTrue(enrollment.getCourse().getId());
            long completedLessons = lessonProgressRepository
                    .countByEnrollmentIdAndIsCompletedTrueAndLessonIsPublishedTrue(enrollmentId);

            if (totalPublishedLessons > 0) {
                BigDecimal percentage = BigDecimal.valueOf(completedLessons)
                        .divide(BigDecimal.valueOf(totalPublishedLessons), 2, RoundingMode.HALF_UP)
                        .multiply(BigDecimal.valueOf(100));
                enrollment.setProgressPercentage(percentage);

                // Tự động đánh dấu khóa học là COMPLETED khi đạt 100%
                if (percentage.compareTo(BigDecimal.valueOf(100)) >= 0) {
                    enrollment.setStatus(EnrollmentStatus.COMPLETED);
                    enrollment.setCompletionDate(LocalDateTime.now());
                }
                enrollmentRepository.save(enrollment);
            }
        }
        // Nếu đã completed rồi thì không làm gì, trả về trạng thái hiện tại

        return enrollmentMapper.toResponse(enrollment);
    }
}
