package com.courseplatform.web.dto.response;

import java.util.List;

public record QuizResponse(Long id, String title, Integer passPercent, int maxScore,
                           List<QuestionResponse> questions) {
}
