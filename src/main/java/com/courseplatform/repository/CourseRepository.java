package com.courseplatform.repository;

import com.courseplatform.entity.Course;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface CourseRepository extends JpaRepository<Course, Long> {

    @Override
    @EntityGraph(attributePaths = {"category", "teacher", "teacher.profile", "tags"})
    Optional<Course> findById(Long id);

    @EntityGraph(attributePaths = {"category", "teacher", "teacher.profile", "tags"})
    List<Course> findByTitleAndTeacherId(String title, Long teacherId);

    @EntityGraph(attributePaths = {"category", "teacher", "teacher.profile", "modules", "modules.quiz"})
    @Query("select c from Course c where c.id = :id")
    Optional<Course> findStructureById(@Param("id") Long id);

    boolean existsByTeacherId(Long teacherId);

    boolean existsByCategoryId(Long categoryId);
}
