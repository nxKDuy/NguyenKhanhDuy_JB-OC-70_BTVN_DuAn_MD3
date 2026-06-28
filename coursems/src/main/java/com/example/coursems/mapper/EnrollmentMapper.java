package com.example.coursems.mapper;

import com.example.coursems.dto.response.EnrollmentResponse;
import com.example.coursems.entity.Enrollment;
import com.example.coursems.entity.LessonProgress;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.stream.Collectors;

@Component
public class EnrollmentMapper {

    public EnrollmentResponse toResponse(Enrollment enrollment) {
        if (enrollment == null) return null;

        List<EnrollmentResponse.LessonProgressResponse> progressList = null;
        if (enrollment.getLessonProgresses() != null) {
            progressList = enrollment.getLessonProgresses().stream()
                    .map(this::toLessonProgressResponse)
                    .collect(Collectors.toList());
        }

        return EnrollmentResponse.builder()
                .id(enrollment.getId())
                .studentId(enrollment.getStudent().getId())
                .studentName(enrollment.getStudent().getFullName())
                .courseId(enrollment.getCourse().getId())
                .courseTitle(enrollment.getCourse().getTitle())
                .enrollmentDate(enrollment.getEnrollmentDate())
                .status(enrollment.getStatus())
                .completionDate(enrollment.getCompletionDate())
                .progressPercentage(enrollment.getProgressPercentage())
                .lessonProgresses(progressList)
                .build();
    }

    private EnrollmentResponse.LessonProgressResponse toLessonProgressResponse(LessonProgress lp) {
        return EnrollmentResponse.LessonProgressResponse.builder()
                .lessonId(lp.getLesson().getId())
                .lessonTitle(lp.getLesson().getTitle())
                .orderIndex(lp.getLesson().getOrderIndex())
                .isCompleted(lp.getIsCompleted())
                .completedAt(lp.getCompletedAt())
                .lastAccessedAt(lp.getLastAccessedAt())
                .build();
    }
}
