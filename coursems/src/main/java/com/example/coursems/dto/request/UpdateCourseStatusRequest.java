package com.example.coursems.dto.request;

import com.example.coursems.entity.enums.CourseStatus;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data
public class UpdateCourseStatusRequest {
    @NotNull(message = "Trạng thái không được để trống")
    private CourseStatus status;
}
