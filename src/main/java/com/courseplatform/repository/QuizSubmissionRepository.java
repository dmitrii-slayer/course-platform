package com.courseplatform.repository;

import com.courseplatform.entity.QuizSubmission;
import java.util.Optional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

public interface QuizSubmissionRepository extends JpaRepository<QuizSubmission, Long> {

    @Override
    @EntityGraph(attributePaths = {"quiz", "student"})
    Optional<QuizSubmission> findById(Long id);

    boolean existsByQuizId(Long quizId);

    boolean existsByQuizModuleId(Long moduleId);

    boolean existsByQuizModuleCourseId(Long courseId);

    boolean existsByStudentId(Long studentId);

    @EntityGraph(attributePaths = {"quiz", "student"})
    Page<QuizSubmission> findByQuizId(Long quizId, Pageable pageable);

    @EntityGraph(attributePaths = {"quiz", "student"})
    Page<QuizSubmission> findByStudentId(Long studentId, Pageable pageable);
}
