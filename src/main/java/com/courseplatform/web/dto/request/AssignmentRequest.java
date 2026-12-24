package com.courseplatform.web.dto.request;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import java.time.LocalDate;

public record AssignmentRequest(
        @NotBlank(message = "Название задания обязательно")
        @Size(max = 200, message = "Название задания не должно превышать 200 символов") String title,
        @Size(max = 4000, message = "Описание не должно превышать 4000 символов") String description,
        LocalDate dueDate,
        @Min(value = 1, message = "Максимальный балл должен быть от 1 до 1000")
        @Max(value = 1000, message = "Максимальный балл должен быть от 1 до 1000") Integer maxScore) {
}
