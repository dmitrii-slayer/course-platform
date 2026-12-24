package com.courseplatform.web.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record CategoryRequest(
        @NotBlank(message = "Название категории обязательно")
        @Size(max = 120, message = "Название категории не должно превышать 120 символов") String name,
        @Size(max = 500, message = "Описание не должно превышать 500 символов") String description) {
}
