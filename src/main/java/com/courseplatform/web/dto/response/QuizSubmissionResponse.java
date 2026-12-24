package com.courseplatform.web.dto.response;

import java.time.LocalDateTime;

public record QuizSubmissionResponse(Long id, Long quizId, String quizTitle, UserBrief student, Integer score,
                                     Integer maxScore, int percent, boolean passed, LocalDateTime takenAt) {
}
