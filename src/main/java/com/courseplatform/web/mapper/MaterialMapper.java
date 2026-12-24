package com.courseplatform.web.mapper;

import com.courseplatform.entity.LessonMaterial;
import com.courseplatform.web.dto.request.MaterialRequest;
import com.courseplatform.web.dto.response.MaterialResponse;
import org.springframework.stereotype.Component;

@Component
public class MaterialMapper {

    public LessonMaterial toMaterial(MaterialRequest request) {
        return new LessonMaterial(request.title(), request.url(), request.type());
    }

    public MaterialResponse toMaterial(LessonMaterial material) {
        return new MaterialResponse(material.getId(), material.getTitle(), material.getUrl(), material.getType());
    }
}
