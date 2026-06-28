package com.example.coursems.controller;

import com.example.coursems.dto.request.EnrollmentRequest;
import com.example.coursems.dto.response.ApiResponse;
import com.example.coursems.dto.response.EnrollmentResponse;
import com.example.coursems.entity.User;
import com.example.coursems.service.EnrollmentService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/enrollments")
@RequiredArgsConstructor
public class EnrollmentController {

    private final EnrollmentService enrollmentService;

    @GetMapping("/my")
    @PreAuthorize("hasRole('STUDENT')")
    public ResponseEntity<ApiResponse<List<EnrollmentResponse>>> getMyEnrollments(
            @AuthenticationPrincipal User currentUser) {
        List<EnrollmentResponse> response = enrollmentService.getMyEnrollments(currentUser.getId());
        return ResponseEntity.ok(ApiResponse.success("Lấy danh sách đăng ký thành công", response));
    }

    @PostMapping
    @PreAuthorize("hasRole('STUDENT')")
    public ResponseEntity<ApiResponse<EnrollmentResponse>> enrollCourse(
            @Valid @RequestBody EnrollmentRequest request,
            @AuthenticationPrincipal User currentUser) {
        EnrollmentResponse response = enrollmentService.enrollCourse(request, currentUser.getId());
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.success("Đăng ký khóa học thành công", response));
    }

    @GetMapping("/{enrollmentId}")
    @PreAuthorize("hasRole('STUDENT')")
    public ResponseEntity<ApiResponse<EnrollmentResponse>> getEnrollmentById(
            @PathVariable Long enrollmentId,
            @AuthenticationPrincipal User currentUser) {
        EnrollmentResponse response = enrollmentService.getEnrollmentById(enrollmentId, currentUser.getId());
        return ResponseEntity.ok(ApiResponse.success("Lấy chi tiết đăng ký thành công", response));
    }

    @PutMapping("/{enrollmentId}/complete_lesson/{lessonId}")
    @PreAuthorize("hasRole('STUDENT')")
    public ResponseEntity<ApiResponse<EnrollmentResponse>> completeLesson(
            @PathVariable Long enrollmentId,
            @PathVariable Long lessonId,
            @AuthenticationPrincipal User currentUser) {
        EnrollmentResponse response = enrollmentService.completeLesson(enrollmentId, lessonId, currentUser.getId());
        return ResponseEntity.ok(ApiResponse.success("Đánh dấu bài học hoàn thành thành công", response));
    }
}
