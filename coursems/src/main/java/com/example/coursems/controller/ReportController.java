package com.example.coursems.controller;

import com.example.coursems.dto.response.ApiResponse;
import com.example.coursems.dto.response.CourseResponse;
import com.example.coursems.service.ReportService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/reports")
@RequiredArgsConstructor
@PreAuthorize("hasRole('ADMIN')")
public class ReportController {

    private final ReportService reportService;

    @GetMapping("/top_courses")
    public ResponseEntity<ApiResponse<List<CourseResponse>>> getTopCourses(
            @RequestParam(defaultValue = "10") int limit) {
        List<CourseResponse> response = reportService.getTopCourses(limit);
        return ResponseEntity.ok(ApiResponse.success("Lấy danh sách khóa học phổ biến thành công", response));
    }

    @GetMapping("/student_progress/{studentId}")
    public ResponseEntity<ApiResponse<Map<String, Object>>> getStudentProgress(
            @PathVariable Long studentId) {
        Map<String, Object> response = reportService.getStudentProgress(studentId);
        return ResponseEntity.ok(ApiResponse.success("Lấy thống kê tiến độ sinh viên thành công", response));
    }

    @GetMapping("/teacher_courses_overview/{teacherId}")
    public ResponseEntity<ApiResponse<Map<String, Object>>> getTeacherCoursesOverview(
            @PathVariable Long teacherId) {
        Map<String, Object> response = reportService.getTeacherCoursesOverview(teacherId);
        return ResponseEntity.ok(ApiResponse.success("Lấy thống kê khóa học giảng viên thành công", response));
    }
}
