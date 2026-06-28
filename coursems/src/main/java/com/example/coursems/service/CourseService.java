package com.example.coursems.service;

import com.example.coursems.dto.request.CreateCourseRequest;
import com.example.coursems.dto.request.UpdateCourseRequest;
import com.example.coursems.dto.request.UpdateCourseStatusRequest;
import com.example.coursems.dto.response.CourseResponse;
import com.example.coursems.dto.response.PagedResponse;
import com.example.coursems.entity.enums.CourseStatus;
import com.example.coursems.entity.enums.Role;

public interface CourseService {
    PagedResponse<CourseResponse> getCourses(CourseStatus status, Long teacherId, String search, int page, int size, Role currentUserRole);
    CourseResponse getCourseById(Long id);
    CourseResponse createCourse(CreateCourseRequest request);
    CourseResponse updateCourse(Long id, UpdateCourseRequest request);
    CourseResponse updateCourseStatus(Long id, UpdateCourseStatusRequest request);
    void deleteCourse(Long id);
}
