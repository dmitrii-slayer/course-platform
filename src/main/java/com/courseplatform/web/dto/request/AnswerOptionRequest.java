package com.courseplatform.web.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record AnswerOptionRequest(
        @NotBlank(message = "Текст варианта обязателен")
        @Size(max = 1000, message = "Текст варианта не должен превышать 1000 символов") String text,
        @NotNull(message = "Нужно указать, правильный ли вариант") Boolean isCorrect) {
}
