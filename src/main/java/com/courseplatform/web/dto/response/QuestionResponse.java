package com.courseplatform.web.dto.response;

import com.courseplatform.entity.QuestionType;
import java.util.List;

public record QuestionResponse(Long id, String text, QuestionType type, List<AnswerOptionResponse> options) {
}
