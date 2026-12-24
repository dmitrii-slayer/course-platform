package com.courseplatform.repository;

import com.courseplatform.entity.LessonMaterial;
import org.springframework.data.jpa.repository.JpaRepository;

public interface LessonMaterialRepository extends JpaRepository<LessonMaterial, Long> {
}
