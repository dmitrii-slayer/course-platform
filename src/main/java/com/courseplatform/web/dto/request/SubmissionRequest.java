package com.courseplatform.web.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record SubmissionRequest(
        @NotNull(message = "Студент обязателен") Long studentId,
        @NotBlank(message = "Содержание решения обязательно")
        @Size(max = 8000, message = "Решение не должно превышать 8000 символов") String content) {
}
