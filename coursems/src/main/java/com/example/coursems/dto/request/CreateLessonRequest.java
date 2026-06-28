package com.example.coursems.dto.request;

import jakarta.validation.constraints.*;
import lombok.Data;

@Data
public class CreateLessonRequest {
    @NotBlank(message = "Tiêu đề bài học không được để trống")
    @Size(max = 255, message = "Tiêu đề không được vượt quá 255 ký tự")
    private String title;

    @Size(max = 500, message = "URL không được vượt quá 500 ký tự")
    private String contentUrl;

    private String textContent;

    @NotNull(message = "Thứ tự bài học không được để trống")
    @Min(value = 1, message = "Thứ tự phải lớn hơn 0")
    private Integer orderIndex;
}
