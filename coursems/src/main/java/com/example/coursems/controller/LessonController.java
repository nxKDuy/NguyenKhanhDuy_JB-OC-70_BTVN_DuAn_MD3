package com.example.coursems.controller;

import com.example.coursems.dto.request.CreateLessonRequest;
import com.example.coursems.dto.request.UpdateLessonRequest;
import com.example.coursems.dto.response.ApiResponse;
import com.example.coursems.dto.response.LessonResponse;
import com.example.coursems.entity.User;
import com.example.coursems.service.LessonService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequiredArgsConstructor
public class LessonController {

    private final LessonService lessonService;

    @GetMapping("/api/courses/{courseId}/lessons")
    public ResponseEntity<ApiResponse<List<LessonResponse>>> getLessonsByCourse(
            @PathVariable Long courseId,
            @AuthenticationPrincipal User currentUser) {
        List<LessonResponse> response = lessonService.getLessonsByCourse(courseId, currentUser);
        return ResponseEntity.ok(ApiResponse.success("Lấy danh sách bài học thành công", response));
    }

    @GetMapping("/api/lessons/{lessonId}")
    public ResponseEntity<ApiResponse<LessonResponse>> getLessonById(@PathVariable Long lessonId) {
        LessonResponse response = lessonService.getLessonById(lessonId);
        return ResponseEntity.ok(ApiResponse.success("Lấy thông tin bài học thành công", response));
    }

    @PostMapping("/api/courses/{courseId}/lessons")
    @PreAuthorize("hasRole('ADMIN') or hasRole('TEACHER')")
    public ResponseEntity<ApiResponse<LessonResponse>> createLesson(
            @PathVariable Long courseId,
            @Valid @RequestBody CreateLessonRequest request,
            @AuthenticationPrincipal User currentUser) {
        LessonResponse response = lessonService.createLesson(
                courseId, request, currentUser.getId(), currentUser.getRole().name());
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.success("Thêm bài học thành công", response));
    }

    @PutMapping("/api/lessons/{lessonId}")
    @PreAuthorize("hasRole('ADMIN') or hasRole('TEACHER')")
    public ResponseEntity<ApiResponse<LessonResponse>> updateLesson(
            @PathVariable Long lessonId,
            @Valid @RequestBody UpdateLessonRequest request,
            @AuthenticationPrincipal User currentUser) {
        LessonResponse response = lessonService.updateLesson(
                lessonId, request, currentUser.getId(), currentUser.getRole().name());
        return ResponseEntity.ok(ApiResponse.success("Cập nhật bài học thành công", response));
    }

    @PutMapping("/api/lessons/{lessonId}/publish")
    @PreAuthorize("hasRole('ADMIN') or hasRole('TEACHER')")
    public ResponseEntity<ApiResponse<LessonResponse>> publishLesson(
            @PathVariable Long lessonId,
            @RequestParam Boolean isPublished,
            @AuthenticationPrincipal User currentUser) {
        LessonResponse response = lessonService.publishLesson(
                lessonId, isPublished, currentUser.getId(), currentUser.getRole().name());
        return ResponseEntity.ok(ApiResponse.success("Cập nhật trạng thái bài học thành công", response));
    }

    @DeleteMapping("/api/lessons/{lessonId}")
    @PreAuthorize("hasRole('ADMIN') or hasRole('TEACHER')")
    public ResponseEntity<ApiResponse<Void>> deleteLesson(
            @PathVariable Long lessonId,
            @AuthenticationPrincipal User currentUser) {
        lessonService.deleteLesson(lessonId, currentUser.getId(), currentUser.getRole().name());
        return ResponseEntity.ok(ApiResponse.success("Xóa bài học thành công"));
    }

    @GetMapping("/api/lessons/{lessonId}/content_preview")
    public ResponseEntity<ApiResponse<LessonResponse>> getContentPreview(@PathVariable Long lessonId) {
        LessonResponse response = lessonService.getContentPreview(lessonId);
        return ResponseEntity.ok(ApiResponse.success("Lấy nội dung xem trước thành công", response));
    }
}
