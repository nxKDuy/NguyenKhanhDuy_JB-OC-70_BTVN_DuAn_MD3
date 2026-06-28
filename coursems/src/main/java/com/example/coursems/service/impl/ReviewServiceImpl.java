package com.example.coursems.service.impl;

import com.example.coursems.dto.request.CreateReviewRequest;
import com.example.coursems.dto.response.PagedResponse;
import com.example.coursems.dto.response.ReviewResponse;
import com.example.coursems.entity.Course;
import com.example.coursems.entity.Review;
import com.example.coursems.entity.User;
import com.example.coursems.exception.ConflictException;
import com.example.coursems.exception.ForbiddenException;
import com.example.coursems.exception.ResourceNotFoundException;
import com.example.coursems.mapper.ReviewMapper;
import com.example.coursems.repository.CourseRepository;
import com.example.coursems.repository.EnrollmentRepository;
import com.example.coursems.repository.ReviewRepository;
import com.example.coursems.repository.UserRepository;
import com.example.coursems.service.ReviewService;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class ReviewServiceImpl implements ReviewService {

    private final ReviewRepository reviewRepository;
    private final CourseRepository courseRepository;
    private final UserRepository userRepository;
    private final EnrollmentRepository enrollmentRepository;
    private final ReviewMapper reviewMapper;

    @Override
    public PagedResponse<ReviewResponse> getCourseReviews(Long courseId, int page, int size) {
        courseRepository.findById(courseId)
                .orElseThrow(() -> new ResourceNotFoundException("Khóa học với ID " + courseId + " không tồn tại"));

        Pageable pageable = PageRequest.of(page, size);
        Page<Review> reviewPage = reviewRepository.findByCourseIdOrderByCreatedAtDesc(courseId, pageable);

        return PagedResponse.<ReviewResponse>builder()
                .items(reviewPage.getContent().stream().map(reviewMapper::toResponse).collect(Collectors.toList()))
                .pagination(PagedResponse.PaginationInfo.builder()
                        .currentPage(page + 1)
                        .pageSize(size)
                        .totalPages(reviewPage.getTotalPages())
                        .totalItems(reviewPage.getTotalElements())
                        .build())
                .build();
    }

    @Override
    @Transactional
    public ReviewResponse createReview(Long courseId, CreateReviewRequest request, Long studentId) {
        Course course = courseRepository.findById(courseId)
                .orElseThrow(() -> new ResourceNotFoundException("Khóa học với ID " + courseId + " không tồn tại"));

        // Sinh viên phải đăng ký khóa học này trước khi đánh giá
        if (!enrollmentRepository.existsByStudentIdAndCourseId(studentId, courseId)) {
            throw new ForbiddenException("Bạn phải đăng ký khóa học này trước khi đánh giá");
        }

        // Sinh viên phải có tiến độ học (progressPercentage > 0) mới được đánh giá
        // Tránh spam review ngay sau khi đăng ký không học bài nào
        enrollmentRepository.findByStudentIdAndCourseId(studentId, courseId)
                .ifPresent(enrollment -> {
                    if (enrollment.getProgressPercentage().compareTo(BigDecimal.ZERO) == 0) {
                        throw new ForbiddenException(
                                "Bạn cần hoàn thành ít nhất một bài học trước khi đánh giá khóa học");
                    }
                });

        // Mỗi sinh viên chỉ được đánh giá một khóa học một lần
        if (reviewRepository.existsByCourseIdAndStudentId(courseId, studentId)) {
            throw new ConflictException("Bạn đã đánh giá khóa học này rồi");
        }

        User student = userRepository.findById(studentId)
                .orElseThrow(() -> new ResourceNotFoundException("Sinh viên không tồn tại"));

        Review review = Review.builder()
                .course(course)
                .student(student)
                .rating(request.getRating())
                .comment(request.getComment())
                .build();

        return reviewMapper.toResponse(reviewRepository.save(review));
    }

    @Override
    @Transactional
    public ReviewResponse updateReview(Long reviewId, CreateReviewRequest request, Long currentUserId, String currentUserRole) {
        Review review = reviewRepository.findById(reviewId)
                .orElseThrow(() -> new ResourceNotFoundException("Đánh giá với ID " + reviewId + " không tồn tại"));

        if (!"ADMIN".equals(currentUserRole) && !review.getStudent().getId().equals(currentUserId)) {
            throw new ForbiddenException("Bạn không có quyền cập nhật đánh giá này");
        }

        if (request.getRating() != null) review.setRating(request.getRating());
        if (request.getComment() != null) review.setComment(request.getComment());

        return reviewMapper.toResponse(reviewRepository.save(review));
    }

    @Override
    @Transactional
    public void deleteReview(Long reviewId, Long currentUserId, String currentUserRole) {
        Review review = reviewRepository.findById(reviewId)
                .orElseThrow(() -> new ResourceNotFoundException("Đánh giá với ID " + reviewId + " không tồn tại"));

        if (!"ADMIN".equals(currentUserRole) && !review.getStudent().getId().equals(currentUserId)) {
            throw new ForbiddenException("Bạn không có quyền xóa đánh giá này");
        }

        reviewRepository.deleteById(reviewId);
    }
}
