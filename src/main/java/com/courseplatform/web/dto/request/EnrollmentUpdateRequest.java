package com.courseplatform.web.dto.request;

import com.courseplatform.entity.EnrollmentStatus;
import jakarta.validation.constraints.NotNull;

public record EnrollmentUpdateRequest(@NotNull(message = "Статус обязателен") EnrollmentStatus status) {
}
