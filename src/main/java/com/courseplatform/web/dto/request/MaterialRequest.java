package com.courseplatform.web.dto.request;

import com.courseplatform.entity.MaterialType;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record MaterialRequest(
        @NotBlank(message = "Название материала обязательно")
        @Size(max = 200, message = "Название не должно превышать 200 символов") String title,
        @NotBlank(message = "Ссылка обязательна")
        @Size(max = 800, message = "Ссылка не должна превышать 800 символов") String url,
        @NotNull(message = "Тип материала обязателен") MaterialType type) {
}
