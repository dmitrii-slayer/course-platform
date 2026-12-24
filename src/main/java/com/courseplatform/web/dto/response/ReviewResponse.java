package com.courseplatform.web.dto.response;

import java.time.LocalDateTime;

public record ReviewResponse(Long id, Long courseId, UserBrief student, Integer rating, String comment,
                             LocalDateTime createdAt) {
}
