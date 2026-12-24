package com.courseplatform.web.mapper;

import com.courseplatform.entity.Assignment;
import com.courseplatform.web.dto.request.AssignmentRequest;
import com.courseplatform.web.dto.response.AssignmentResponse;
import org.springframework.stereotype.Component;

@Component
public class AssignmentMapper {

    public Assignment toAssignment(AssignmentRequest request) {
        return new Assignment(request.title(), request.description(), request.dueDate(), request.maxScore());
    }

    public AssignmentResponse toAssignment(Assignment assignment) {
        return new AssignmentResponse(assignment.getId(), assignment.getTitle(), assignment.getDescription(),
                assignment.getDueDate(), assignment.getMaxScore(),
                assignment.getLesson() == null ? null : assignment.getLesson().getId(),
                assignment.getSubmissionCount());
    }
}
