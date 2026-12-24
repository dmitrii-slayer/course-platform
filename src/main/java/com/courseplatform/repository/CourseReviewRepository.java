package com.courseplatform.repository;

import com.courseplatform.entity.CourseReview;
import java.util.Optional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

public interface CourseReviewRepository extends JpaRepository<CourseReview, Long> {

    @Override
    @EntityGraph(attributePaths = {"course", "student"})
    Optional<CourseReview> findById(Long id);

    boolean existsByCourseIdAndStudentId(Long courseId, Long studentId);

    boolean existsByCourseId(Long courseId);

    boolean existsByStudentId(Long studentId);

    @EntityGraph(attributePaths = {"course", "student"})
    Page<CourseReview> findByCourseId(Long courseId, Pageable pageable);

    @EntityGraph(attributePaths = {"course", "student"})
    Page<CourseReview> findByStudentId(Long studentId, Pageable pageable);

    @Query("select avg(r.rating) from CourseReview r where r.course.id = :courseId")
    Double averageRatingOfCourse(Long courseId);
}
