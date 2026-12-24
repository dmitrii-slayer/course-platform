package com.courseplatform.web.dto.response;

import com.courseplatform.entity.UserRole;
import java.time.LocalDateTime;

public record UserResponse(Long id, String name, String email, UserRole role,
                           LocalDateTime createdAt, ProfileResponse profile) {
}
