package com.courseplatform.web.mapper;

import com.courseplatform.entity.Category;
import com.courseplatform.web.dto.response.CategoryResponse;
import org.springframework.stereotype.Component;

@Component
public class CategoryMapper {

    public CategoryResponse toCategory(Category category) {
        return new CategoryResponse(category.getId(), category.getName(), category.getDescription());
    }
}
