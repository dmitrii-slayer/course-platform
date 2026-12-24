package com.courseplatform.web.dto.response;

import java.util.List;

public record ModuleResponse(Long id, String title, String description, Integer orderIndex,
                             List<LessonResponse> lessons, QuizResponse quiz) {
}
