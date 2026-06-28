package com.example.coursems.service;

import com.example.coursems.dto.response.CourseResponse;
import com.example.coursems.dto.response.EnrollmentResponse;

import java.util.List;
import java.util.Map;

public interface ReportService {
    List<CourseResponse> getTopCourses(int limit);
    Map<String, Object> getStudentProgress(Long studentId);
    Map<String, Object> getTeacherCoursesOverview(Long teacherId);
}
