package com.courseplatform.repository;

import com.courseplatform.entity.Enrollment;
import com.courseplatform.entity.EnrollmentStatus;
import java.util.Optional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

public interface EnrollmentRepository extends JpaRepository<Enrollment, Long> {

    @EntityGraph(attributePaths = {"student", "course"})
    Optional<Enrollment> findByStudentIdAndCourseId(Long studentId, Long courseId);

    boolean existsByStudentIdAndCourseIdAndStatus(Long studentId, Long courseId, EnrollmentStatus status);

    @EntityGraph(attributePaths = {"student", "course"})
    Page<Enrollment> findByCourseId(Long courseId, Pageable pageable);

    @EntityGraph(attributePaths = {"student", "course"})
    Page<Enrollment> findByStudentId(Long studentId, Pageable pageable);

    long countByCourseId(Long courseId);

    boolean existsByCourseId(Long courseId);

    boolean existsByStudentId(Long studentId);

}
