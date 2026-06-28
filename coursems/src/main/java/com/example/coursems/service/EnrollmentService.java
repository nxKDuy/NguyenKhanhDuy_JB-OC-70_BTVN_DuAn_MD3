package com.example.coursems.service;

import com.example.coursems.dto.request.EnrollmentRequest;
import com.example.coursems.dto.response.EnrollmentResponse;

import java.util.List;

public interface EnrollmentService {
    List<EnrollmentResponse> getMyEnrollments(Long studentId);
    EnrollmentResponse enrollCourse(EnrollmentRequest request, Long studentId);
    EnrollmentResponse getEnrollmentById(Long enrollmentId, Long studentId);
    EnrollmentResponse completeLesson(Long enrollmentId, Long lessonId, Long studentId);
}
