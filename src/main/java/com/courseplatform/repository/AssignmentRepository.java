package com.courseplatform.repository;

import com.courseplatform.entity.Assignment;
import java.util.Optional;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

public interface AssignmentRepository extends JpaRepository<Assignment, Long> {

    @Override
    @EntityGraph(attributePaths = "lesson")
    Optional<Assignment> findById(Long id);
}
