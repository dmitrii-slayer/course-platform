package com.courseplatform.web.dto.request;

import com.courseplatform.entity.UserRole;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record UserCreateRequest(
        @NotBlank(message = "Имя пользователя обязательно")
        @Size(max = 120, message = "Имя не должно превышать 120 символов") String name,
        @NotBlank(message = "Email обязателен")
        @Email(message = "Некорректный email")
        @Size(max = 180, message = "Email не должен превышать 180 символов") String email,
        @NotNull(message = "Роль обязательна") UserRole role,
        @Valid ProfileRequest profile) {
}
