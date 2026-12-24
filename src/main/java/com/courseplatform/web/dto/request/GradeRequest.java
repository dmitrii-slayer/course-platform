package com.courseplatform.web.dto.request;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record GradeRequest(
        @NotNull(message = "Балл обязателен")
        @Min(value = 0, message = "Балл не может быть отрицательным")
        @Max(value = 1000, message = "Балл слишком велик") Integer score,
        @Size(max = 2000, message = "Комментарий не должен превышать 2000 символов") String feedback) {
}
