package com.example.coursems.service;

import com.example.coursems.dto.request.CreateReviewRequest;
import com.example.coursems.dto.response.PagedResponse;
import com.example.coursems.dto.response.ReviewResponse;

public interface ReviewService {
    PagedResponse<ReviewResponse> getCourseReviews(Long courseId, int page, int size);
    ReviewResponse createReview(Long courseId, CreateReviewRequest request, Long studentId);
    ReviewResponse updateReview(Long reviewId, CreateReviewRequest request, Long currentUserId, String currentUserRole);
    void deleteReview(Long reviewId, Long currentUserId, String currentUserRole);
}
