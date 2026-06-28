package com.example.coursems.mapper;

import com.example.coursems.dto.response.CourseResponse;
import com.example.coursems.dto.response.LessonResponse;
import com.example.coursems.entity.Course;
import com.example.coursems.entity.Lesson;
import com.example.coursems.entity.enums.CourseStatus;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.stream.Collectors;

@Component
@RequiredArgsConstructor
public class CourseMapper {

    private final LessonMapper lessonMapper;

    public CourseResponse toResponse(Course course) {
        if (course == null) return null;
        return CourseResponse.builder()
                .id(course.getId())
                .title(course.getTitle())
                .description(course.getDescription())
                .teacher(CourseResponse.TeacherInfo.builder()
                        .id(course.getTeacher().getId())
                        .fullName(course.getTeacher().getFullName())
                        .email(course.getTeacher().getEmail())
                        .build())
                .price(course.getPrice())
                .durationHours(course.getDurationHours())
                .status(course.getStatus())
                .createdAt(course.getCreatedAt())
                .updatedAt(course.getUpdatedAt())
                .build();
    }

    public CourseResponse toResponseWithPublishedLessons(Course course) {
        CourseResponse response = toResponse(course);
        if (response != null && course.getLessons() != null) {
            List<LessonResponse> publishedLessons = course.getLessons().stream()
                    .filter(Lesson::getIsPublished)
                    .sorted((a, b) -> a.getOrderIndex().compareTo(b.getOrderIndex()))
                    .map(lessonMapper::toResponse)
                    .collect(Collectors.toList());
            response.setLessons(publishedLessons);
        }
        return response;
    }
}
