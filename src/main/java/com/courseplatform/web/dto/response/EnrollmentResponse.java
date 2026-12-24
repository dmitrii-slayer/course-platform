package com.courseplatform.web.dto.response;

import com.courseplatform.entity.EnrollmentStatus;
import java.time.LocalDateTime;

public record EnrollmentResponse(Long id, Long courseId, String courseTitle, UserBrief student,
                                 LocalDateTime enrollDate, EnrollmentStatus status) {
}
