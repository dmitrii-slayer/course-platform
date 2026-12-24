package com.courseplatform.repository;

import com.courseplatform.entity.Lesson;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface LessonRepository extends JpaRepository<Lesson, Long> {

    boolean existsByModuleIdAndOrderIndex(Long moduleId, Integer orderIndex);

    boolean existsByModuleIdAndOrderIndexAndIdNot(Long moduleId, Integer orderIndex, Long id);

    @Query("select coalesce(max(l.orderIndex), 0) from Lesson l where l.module.id = :moduleId")
    int findMaxOrderIndex(@Param("moduleId") Long moduleId);
}
