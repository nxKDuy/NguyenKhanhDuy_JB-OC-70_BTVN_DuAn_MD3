package com.example.coursems.service.impl;

import com.example.coursems.dto.response.CourseResponse;
import com.example.coursems.entity.Course;
import com.example.coursems.entity.Enrollment;
import com.example.coursems.entity.User;
import com.example.coursems.entity.enums.Role;
import com.example.coursems.exception.ForbiddenException;
import com.example.coursems.exception.ResourceNotFoundException;
import com.example.coursems.mapper.CourseMapper;
import com.example.coursems.repository.*;
import com.example.coursems.service.ReportService;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class ReportServiceImpl implements ReportService {

    private final CourseRepository courseRepository;
    private final UserRepository userRepository;
    private final EnrollmentRepository enrollmentRepository;
    private final LessonRepository lessonRepository;
    private final CourseMapper courseMapper;

    @Override
    public List<CourseResponse> getTopCourses(int limit) {
        return courseRepository.findTopCoursesByEnrollmentCount(PageRequest.of(0, limit))
                .stream().map(courseMapper::toResponse).collect(Collectors.toList());
    }

    @Override
    public Map<String, Object> getStudentProgress(Long studentId) {
        User student = userRepository.findById(studentId)
                .orElseThrow(() -> new ResourceNotFoundException("Sinh viên với ID " + studentId + " không tồn tại"));

        if (student.getRole() != Role.STUDENT) {
            throw new ForbiddenException("Người dùng này không phải STUDENT");
        }

        List<Enrollment> enrollments = enrollmentRepository.findByStudentId(studentId);

        Map<String, Object> report = new HashMap<>();
        report.put("studentId", studentId);
        report.put("studentName", student.getFullName());
        report.put("totalEnrollments", enrollments.size());
        report.put("completedCourses", enrollments.stream()
                .filter(e -> e.getProgressPercentage().doubleValue() >= 100)
                .count());
        report.put("enrollments", enrollments.stream().map(e -> {
            Map<String, Object> info = new HashMap<>();
            info.put("courseId", e.getCourse().getId());
            info.put("courseTitle", e.getCourse().getTitle());
            info.put("status", e.getStatus());
            info.put("progressPercentage", e.getProgressPercentage());
            info.put("enrollmentDate", e.getEnrollmentDate());
            info.put("completionDate", e.getCompletionDate());
            return info;
        }).collect(Collectors.toList()));

        return report;
    }

    @Override
    public Map<String, Object> getTeacherCoursesOverview(Long teacherId) {
        User teacher = userRepository.findById(teacherId)
                .orElseThrow(() -> new ResourceNotFoundException("Giảng viên với ID " + teacherId + " không tồn tại"));

        if (teacher.getRole() != Role.TEACHER) {
            throw new ForbiddenException("Người dùng này không phải TEACHER");
        }

        List<Course> courses = courseRepository.findByTeacherId(teacherId, PageRequest.of(0, Integer.MAX_VALUE))
                .getContent();

        Map<String, Object> report = new HashMap<>();
        report.put("teacherId", teacherId);
        report.put("teacherName", teacher.getFullName());
        report.put("totalCourses", courses.size());
        report.put("courses", courses.stream().map(c -> {
            Map<String, Object> info = new HashMap<>();
            info.put("courseId", c.getId());
            info.put("courseTitle", c.getTitle());
            info.put("status", c.getStatus());
            info.put("totalLessons", lessonRepository.countByCourseId(c.getId()));
            info.put("totalEnrollments", enrollmentRepository.countByCourseId(c.getId()));
            return info;
        }).collect(Collectors.toList()));

        return report;
    }
}
