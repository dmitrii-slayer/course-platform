package com.courseplatform.web.dto.response;

import java.time.LocalDate;

public record AssignmentResponse(Long id, String title, String description, LocalDate dueDate,
                                 Integer maxScore, Long lessonId, long submissionCount) {
}
