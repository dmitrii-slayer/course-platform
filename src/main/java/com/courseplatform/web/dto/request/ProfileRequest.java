package com.courseplatform.web.dto.request;

import jakarta.validation.constraints.Size;

public record ProfileRequest(
        @Size(max = 2000, message = "Биография не должна превышать 2000 символов") String bio,
        @Size(max = 500, message = "Ссылка на аватар не должна превышать 500 символов") String avatarUrl,
        @Size(max = 32, message = "Телефон не должен превышать 32 символа") String phone,
        @Size(max = 120, message = "Город не должен превышать 120 символов") String city) {
}
