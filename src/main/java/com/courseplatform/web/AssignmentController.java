package com.courseplatform.web;

import com.courseplatform.entity.Assignment;
import com.courseplatform.entity.Submission;
import com.courseplatform.service.ContentService;
import com.courseplatform.service.SubmissionService;
import com.courseplatform.web.dto.request.AssignmentRequest;
import com.courseplatform.web.dto.request.GradeRequest;
import com.courseplatform.web.dto.request.SubmissionRequest;
import com.courseplatform.web.dto.response.AssignmentResponse;
import com.courseplatform.web.dto.response.SubmissionResponse;
import com.courseplatform.web.mapper.AssignmentMapper;
import com.courseplatform.web.mapper.SubmissionMapper;
import jakarta.validation.Valid;
import java.net.URI;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api")
@RequiredArgsConstructor
public class AssignmentController {

    private final ContentService contentService;
    private final SubmissionService submissionService;
    private final AssignmentMapper assignmentMapper;
    private final SubmissionMapper submissionMapper;

    @PostMapping("/lessons/{lessonId}/assignments")
    public ResponseEntity<AssignmentResponse> createAssignment(
            @PathVariable Long lessonId, @Valid @RequestBody AssignmentRequest request) {
        Assignment createdAssignment = contentService.createAssignment(lessonId,
                assignmentMapper.toAssignment(request));
        return ResponseEntity.created(URI.create("/api/assignments/" + createdAssignment.getId()))
                .body(assignmentMapper.toAssignment(createdAssignment));
    }

    @GetMapping("/assignments/{id}")
    public AssignmentResponse findAssignment(@PathVariable Long id) {
        return assignmentMapper.toAssignment(contentService.findAssignment(id));
    }

    @PutMapping("/assignments/{id}")
    public AssignmentResponse updateAssignment(@PathVariable Long id,
                                               @Valid @RequestBody AssignmentRequest request) {
        return assignmentMapper.toAssignment(
                contentService.updateAssignment(id, assignmentMapper.toAssignment(request)));
    }

    @DeleteMapping("/assignments/{id}")
    public ResponseEntity<Void> deleteAssignment(@PathVariable Long id) {
        contentService.removeAssignment(id);
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/assignments/{assignmentId}/submissions")
    public ResponseEntity<SubmissionResponse> submit(
            @PathVariable Long assignmentId, @Valid @RequestBody SubmissionRequest request) {
        Submission createdSubmission = submissionService.submit(assignmentId, request.studentId(), request.content());
        return ResponseEntity.created(URI.create("/api/submissions/" + createdSubmission.getId()))
                .body(submissionMapper.toSubmission(createdSubmission));
    }

    @GetMapping("/assignments/{assignmentId}/submissions")
    public Page<SubmissionResponse> findSubmissionsOfAssignment(@PathVariable Long assignmentId,
                                                               @PageableDefault(size = 20, sort = "id") Pageable pageable) {
        return submissionService.findByAssignment(assignmentId, pageable).map(submissionMapper::toSubmission);
    }

    @GetMapping("/submissions/{id}")
    public SubmissionResponse findSubmission(@PathVariable Long id) {
        return submissionMapper.toSubmission(submissionService.findById(id));
    }

    @PutMapping("/submissions/{id}/grade")
    public SubmissionResponse grade(@PathVariable Long id, @Valid @RequestBody GradeRequest request) {
        return submissionMapper.toSubmission(submissionService.grade(id, request.score(), request.feedback()));
    }

    @PutMapping("/submissions/{id}")
    public SubmissionResponse updateSubmission(@PathVariable Long id,
                                               @Valid @RequestBody SubmissionRequest request) {
        return submissionMapper.toSubmission(
                submissionService.updateContent(id, request.studentId(), request.content()));
    }

    @DeleteMapping("/submissions/{id}")
    public ResponseEntity<Void> deleteSubmission(@PathVariable Long id) {
        submissionService.delete(id);
        return ResponseEntity.noContent().build();
    }
}
