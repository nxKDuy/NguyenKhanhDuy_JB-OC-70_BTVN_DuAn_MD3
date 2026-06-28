package com.example.coursems.controller;

import com.example.coursems.dto.request.CreateCourseRequest;
import com.example.coursems.dto.request.UpdateCourseRequest;
import com.example.coursems.dto.request.UpdateCourseStatusRequest;
import com.example.coursems.dto.response.ApiResponse;
import com.example.coursems.dto.response.CourseResponse;
import com.example.coursems.dto.response.PagedResponse;
import com.example.coursems.entity.User;
import com.example.coursems.entity.enums.CourseStatus;
import com.example.coursems.service.CourseService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/courses")
@RequiredArgsConstructor
public class CourseController {

    private final CourseService courseService;

    @GetMapping
    public ResponseEntity<ApiResponse<PagedResponse<CourseResponse>>> getCourses(
            @RequestParam(required = false) CourseStatus status,
            @RequestParam(required = false) Long teacherId,
            @RequestParam(required = false) String search,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size,
            @AuthenticationPrincipal User currentUser) {
        PagedResponse<CourseResponse> response = courseService.getCourses(
                status, teacherId, search, page, size, currentUser.getRole());
        return ResponseEntity.ok(ApiResponse.success("Lấy danh sách khóa học thành công", response));
    }

    @GetMapping("/{courseId}")
    public ResponseEntity<ApiResponse<CourseResponse>> getCourseById(@PathVariable Long courseId) {
        CourseResponse response = courseService.getCourseById(courseId);
        return ResponseEntity.ok(ApiResponse.success("Lấy thông tin khóa học thành công", response));
    }

    @PostMapping
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ApiResponse<CourseResponse>> createCourse(
            @Valid @RequestBody CreateCourseRequest request) {
        CourseResponse response = courseService.createCourse(request);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.success("Tạo khóa học thành công", response));
    }

    @PutMapping("/{courseId}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ApiResponse<CourseResponse>> updateCourse(
            @PathVariable Long courseId,
            @Valid @RequestBody UpdateCourseRequest request) {
        CourseResponse response = courseService.updateCourse(courseId, request);
        return ResponseEntity.ok(ApiResponse.success("Cập nhật khóa học thành công", response));
    }

    @PutMapping("/{courseId}/status")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ApiResponse<CourseResponse>> updateCourseStatus(
            @PathVariable Long courseId,
            @Valid @RequestBody UpdateCourseStatusRequest request) {
        CourseResponse response = courseService.updateCourseStatus(courseId, request);
        return ResponseEntity.ok(ApiResponse.success("Cập nhật trạng thái khóa học thành công", response));
    }

    @DeleteMapping("/{courseId}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ApiResponse<Void>> deleteCourse(@PathVariable Long courseId) {
        courseService.deleteCourse(courseId);
        return ResponseEntity.ok(ApiResponse.success("Xóa khóa học thành công"));
    }
}
