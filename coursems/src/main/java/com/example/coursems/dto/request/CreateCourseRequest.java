package com.example.coursems.dto.request;

import jakarta.validation.constraints.*;
import lombok.Data;

import java.math.BigDecimal;

@Data
public class CreateCourseRequest {
    @NotBlank(message = "Tiêu đề khóa học không được để trống")
    @Size(max = 255, message = "Tiêu đề không được vượt quá 255 ký tự")
    private String title;

    private String description;

    @NotNull(message = "ID giảng viên không được để trống")
    private Long teacherId;

    @DecimalMin(value = "0.0", message = "Giá không được âm")
    private BigDecimal price = BigDecimal.ZERO;

    @Min(value = 1, message = "Thời lượng phải lớn hơn 0")
    private Integer durationHours;
}
