package com.courseplatform.web.dto.request;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import java.util.List;

public record ModuleCreateRequest(
        @NotBlank(message = "Название модуля обязательно")
        @Size(max = 200, message = "Название модуля не должно превышать 200 символов") String title,
        @Size(max = 2000, message = "Описание не должно превышать 2000 символов") String description,
        @Positive(message = "Порядковый номер должен быть положительным") Integer orderIndex,
        List<@Valid LessonCreateRequest> lessons) {
}
