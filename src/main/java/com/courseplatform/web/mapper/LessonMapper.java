package com.courseplatform.web.mapper;

import com.courseplatform.entity.Assignment;
import com.courseplatform.entity.Lesson;
import com.courseplatform.entity.LessonMaterial;
import com.courseplatform.web.dto.request.LessonCreateRequest;
import com.courseplatform.web.dto.response.AssignmentResponse;
import com.courseplatform.web.dto.response.LessonResponse;
import com.courseplatform.web.dto.response.MaterialResponse;
import java.util.Comparator;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class LessonMapper {

    private final MaterialMapper materialMapper;
    private final AssignmentMapper assignmentMapper;

    public Lesson toLesson(LessonCreateRequest request) {
        Lesson lesson = new Lesson(request.title(), request.orderIndex());
        lesson.setContent(request.content());
        lesson.setVideoUrl(request.videoUrl());
        if (request.materials() != null) {
            request.materials().forEach(material -> lesson.addMaterial(materialMapper.toMaterial(material)));
        }
        if (request.assignments() != null) {
            request.assignments().forEach(
                    assignment -> lesson.addAssignment(assignmentMapper.toAssignment(assignment)));
        }
        return lesson;
    }

    public LessonResponse toLesson(Lesson lesson) {
        List<MaterialResponse> materials = lesson.getMaterials().stream()
                .sorted(Comparator.comparing(LessonMaterial::getId))
                .map(materialMapper::toMaterial)
                .toList();
        List<AssignmentResponse> assignments = lesson.getAssignments().stream()
                .sorted(Comparator.comparing(Assignment::getId))
                .map(assignmentMapper::toAssignment)
                .toList();
        return new LessonResponse(lesson.getId(), lesson.getTitle(), lesson.getContent(), lesson.getVideoUrl(),
                lesson.getOrderIndex(), materials, assignments);
    }
}
