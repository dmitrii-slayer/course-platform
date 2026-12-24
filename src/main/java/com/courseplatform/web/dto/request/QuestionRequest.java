package com.courseplatform.web.dto.request;

import com.courseplatform.entity.QuestionType;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.util.List;

public record QuestionRequest(
        @NotBlank(message = "Текст вопроса обязателен")
        @Size(max = 2000, message = "Текст вопроса не должен превышать 2000 символов") String text,
        @NotNull(message = "Тип вопроса обязателен") QuestionType type,
        @NotEmpty(message = "У вопроса должен быть хотя бы один вариант ответа")
        List<@Valid AnswerOptionRequest> options) {
}
