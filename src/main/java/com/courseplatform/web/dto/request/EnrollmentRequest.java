package com.courseplatform.web.dto.request;

import jakarta.validation.constraints.NotNull;

public record EnrollmentRequest(@NotNull(message = "Студент обязателен") Long studentId) {
}
