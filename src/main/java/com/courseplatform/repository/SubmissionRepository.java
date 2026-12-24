package com.courseplatform.repository;

import com.courseplatform.entity.Submission;
import java.util.Optional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

public interface SubmissionRepository extends JpaRepository<Submission, Long> {

    @Override
    @EntityGraph(attributePaths = {"assignment", "student"})
    Optional<Submission> findById(Long id);

    boolean existsByAssignmentIdAndStudentId(Long assignmentId, Long studentId);

    boolean existsByAssignmentIdAndScoreGreaterThan(Long assignmentId, Integer score);

    boolean existsByAssignmentId(Long assignmentId);

    boolean existsByAssignmentLessonId(Long lessonId);

    boolean existsByAssignmentLessonModuleId(Long moduleId);

    boolean existsByAssignmentLessonModuleCourseId(Long courseId);

    boolean existsByStudentId(Long studentId);

    long countByAssignmentId(Long assignmentId);

    @EntityGraph(attributePaths = {"assignment", "student"})
    Page<Submission> findByAssignmentId(Long assignmentId, Pageable pageable);

    @EntityGraph(attributePaths = {"assignment", "student"})
    Page<Submission> findByStudentId(Long studentId, Pageable pageable);
}
