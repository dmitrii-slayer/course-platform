package com.courseplatform.web.dto.request;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import java.time.LocalDate;
import java.util.List;

public record CourseCreateRequest(
        @NotBlank(message = "Название курса обязательно")
        @Size(max = 200, message = "Название не должно превышать 200 символов") String title,
        @Size(max = 4000, message = "Описание не должно превышать 4000 символов") String description,
        @Positive(message = "Длительность должна быть положительной") Integer durationHours,
        LocalDate startDate,
        @NotNull(message = "Категория обязательна") Long categoryId,
        @NotNull(message = "Преподаватель обязателен") Long teacherId,
        List<@NotBlank(message = "Тег не может быть пустым")
             @Size(max = 60, message = "Тег не должен превышать 60 символов") String> tags,
        List<@Valid ModuleCreateRequest> modules) {
}
