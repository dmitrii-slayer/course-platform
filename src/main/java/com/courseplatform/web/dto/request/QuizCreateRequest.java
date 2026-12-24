package com.courseplatform.web.dto.request;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.Size;
import java.util.List;

public record QuizCreateRequest(
        @NotBlank(message = "Название теста обязательно")
        @Size(max = 200, message = "Название теста не должно превышать 200 символов") String title,
        @Min(value = 1, message = "Проходной процент должен быть от 1 до 100")
        @Max(value = 100, message = "Проходной процент должен быть от 1 до 100") Integer passPercent,
        @NotEmpty(message = "Тест должен содержать хотя бы один вопрос")
        List<@Valid QuestionRequest> questions) {
}
