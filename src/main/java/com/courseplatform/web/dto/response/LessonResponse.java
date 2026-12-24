package com.courseplatform.web.dto.response;

import java.util.List;

public record LessonResponse(Long id, String title, String content, String videoUrl, Integer orderIndex,
                             List<MaterialResponse> materials, List<AssignmentResponse> assignments) {
}
