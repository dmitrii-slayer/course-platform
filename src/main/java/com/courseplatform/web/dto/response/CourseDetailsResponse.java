package com.courseplatform.web.dto.response;

import java.time.LocalDate;
import java.util.List;

public record CourseDetailsResponse(Long id, String title, String description, Integer durationHours,
                                    LocalDate startDate, CategoryResponse category, UserBrief teacher,
                                    List<String> tags, long enrollmentCount, List<ModuleResponse> modules) {
}
