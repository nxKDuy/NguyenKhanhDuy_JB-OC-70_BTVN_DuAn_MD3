package com.example.coursems.dto.request;

import jakarta.validation.constraints.*;
import lombok.Data;

@Data
public class CreateNotificationRequest {
    @NotNull(message = "ID người dùng không được để trống")
    private Long userId;

    @NotBlank(message = "Nội dung thông báo không được để trống")
    private String message;

    @Size(max = 50)
    private String type;

    @Size(max = 500)
    private String targetUrl;
}
