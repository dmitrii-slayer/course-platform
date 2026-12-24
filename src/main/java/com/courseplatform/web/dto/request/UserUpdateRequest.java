package com.courseplatform.web.dto.request;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record UserUpdateRequest(
        @NotBlank(message = "Имя пользователя обязательно")
        @Size(max = 120, message = "Имя не должно превышать 120 символов") String name,
        @Valid ProfileRequest profile) {
}
