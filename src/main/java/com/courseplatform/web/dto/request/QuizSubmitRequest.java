package com.courseplatform.web.dto.request;

import jakarta.validation.constraints.NotNull;
import java.util.List;
import java.util.Map;

public record QuizSubmitRequest(
        @NotNull(message = "Студент обязателен") Long studentId,
        @NotNull(message = "Ответы обязательны") Map<Long, List<Long>> answers) {
}
