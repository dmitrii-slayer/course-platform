package com.courseplatform.web.dto.response;

import com.courseplatform.entity.MaterialType;

public record MaterialResponse(Long id, String title, String url, MaterialType type) {
}
