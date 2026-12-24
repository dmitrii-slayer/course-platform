package com.courseplatform.repository;

import com.courseplatform.entity.Module;
import java.util.Optional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface ModuleRepository extends JpaRepository<Module, Long> {

    boolean existsByCourseIdAndOrderIndex(Long courseId, Integer orderIndex);

    boolean existsByCourseIdAndOrderIndexAndIdNot(Long courseId, Integer orderIndex, Long id);

    @Query("select coalesce(max(m.orderIndex), 0) from Module m where m.course.id = :courseId")
    int findMaxOrderIndex(@Param("courseId") Long courseId);

    @EntityGraph(attributePaths = "quiz")
    Page<Module> findByCourseId(Long courseId, Pageable pageable);

    @Override
    @EntityGraph(attributePaths = "quiz")
    Optional<Module> findById(Long id);
}
