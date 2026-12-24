package com.courseplatform.service;

import com.courseplatform.entity.Assignment;
import com.courseplatform.entity.Submission;
import com.courseplatform.entity.SubmissionStatus;
import com.courseplatform.entity.User;
import com.courseplatform.exception.BusinessException;
import com.courseplatform.repository.SubmissionRepository;
import java.time.LocalDate;
import java.time.LocalDateTime;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class SubmissionService {

    private final SubmissionRepository submissionRepository;
    private final ContentService contentService;
    private final UserService userService;
    private final EnrollmentService enrollmentService;

    @Transactional
    public Submission submit(Long assignmentId, Long studentId, String content) {
        requireNotBlank(content, "Содержание решения обязательно");
        Assignment assignment = contentService.requireAssignment(assignmentId);
        User student = userService.requireStudent(studentId);
        requireActiveEnrollment(student.getId(), assignment);
        requireBeforeDeadline(assignment);
        if (submissionRepository.existsByAssignmentIdAndStudentId(assignmentId, student.getId())) {
            throw BusinessException.conflict(
                    "Студент %d уже отправил решение по заданию %d".formatted(student.getId(), assignmentId));
        }
        Submission submission = new Submission(assignment, student, content, LocalDateTime.now());
        return submissionRepository.save(submission);
    }

    @Transactional
    public Submission grade(Long submissionId, int score, String feedback) {
        Submission submission = findById(submissionId);
        int maxScore = submission.getAssignment().getMaxScore();
        if (score > maxScore) {
            throw BusinessException.rule(
                    "Балл %d превышает максимальный балл задания %d".formatted(score, maxScore));
        }
        if (score < 0) {
            throw BusinessException.rule("Балл должен быть от 0 до максимального балла задания");
        }
        submission.grade(score, feedback);
        return submission;
    }

    @Transactional
    public Submission updateContent(Long submissionId, Long studentId, String content) {
        requireNotBlank(content, "Содержание решения обязательно");
        Submission submission = findById(submissionId);
        if (!submission.getStudent().getId().equals(studentId)) {
            throw BusinessException.rule("Редактировать решение может только его автор");
        }
        if (submission.getStatus() == SubmissionStatus.GRADED) {
            throw BusinessException.rule("Проверенное решение редактировать нельзя");
        }
        Assignment assignment = submission.getAssignment();
        requireBeforeDeadline(assignment);
        requireActiveEnrollment(submission.getStudent().getId(), assignment);
        submission.setContent(content);
        return submission;
    }

    public Submission findById(Long id) {
        return submissionRepository.findById(id).orElseThrow(() -> BusinessException.notFound("Решение", id));
    }

    public Page<Submission> findByAssignment(Long assignmentId, Pageable pageable) {
        contentService.requireAssignment(assignmentId);
        return submissionRepository.findByAssignmentId(assignmentId, pageable);
    }

    public Page<Submission> findByStudent(Long studentId, Pageable pageable) {
        userService.requireUser(studentId);
        return submissionRepository.findByStudentId(studentId, pageable);
    }

    @Transactional
    public void delete(Long id) {
        Submission submission = findById(id);
        if (submission.getStatus() == SubmissionStatus.GRADED) {
            throw BusinessException.rule("Нельзя удалить проверенное решение: оценка уже выставлена");
        }
        submissionRepository.delete(submission);
    }

    private void requireActiveEnrollment(Long studentId, Assignment assignment) {
        Long courseId = assignment.getLesson().getModule().getCourse().getId();
        if (!enrollmentService.isActivelyEnrolled(studentId, courseId)) {
            throw BusinessException.rule(
                    "Учебное действие доступно только студенту с активной записью на курс %d".formatted(courseId));
        }
    }

    private static void requireBeforeDeadline(Assignment assignment) {
        if (assignment.getDueDate() != null && assignment.getDueDate().isBefore(LocalDate.now())) {
            throw BusinessException.rule("Дедлайн задания истёк %s".formatted(assignment.getDueDate()));
        }
    }

    private static void requireNotBlank(String value, String message) {
        if (value == null || value.isBlank()) {
            throw BusinessException.rule(message);
        }
    }
}
