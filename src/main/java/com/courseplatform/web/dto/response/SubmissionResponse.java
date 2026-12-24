package com.courseplatform.web.dto.response;

import com.courseplatform.entity.SubmissionStatus;
import java.time.LocalDateTime;

public record SubmissionResponse(Long id, Long assignmentId, String assignmentTitle, UserBrief student,
                                 LocalDateTime submittedAt, String content, Integer score, String feedback,
                                 SubmissionStatus status) {
}
