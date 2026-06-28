package com.example.coursems.dto.response;

import com.example.coursems.entity.enums.EnrollmentStatus;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class EnrollmentResponse {
    private Long id;
    private Long studentId;
    private String studentName;
    private Long courseId;
    private String courseTitle;
    private LocalDateTime enrollmentDate;
    private EnrollmentStatus status;
    private LocalDateTime completionDate;
    private BigDecimal progressPercentage;
    private List<LessonProgressResponse> lessonProgresses;

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class LessonProgressResponse {
        private Long lessonId;
        private String lessonTitle;
        private Integer orderIndex;
        private Boolean isCompleted;
        private LocalDateTime completedAt;
        private LocalDateTime lastAccessedAt;
    }
}
