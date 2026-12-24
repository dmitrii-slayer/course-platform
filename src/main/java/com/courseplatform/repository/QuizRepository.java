package com.courseplatform.repository;

import com.courseplatform.entity.Quiz;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface QuizRepository extends JpaRepository<Quiz, Long> {

    boolean existsByModuleId(Long moduleId);

    Optional<Quiz> findByModuleId(Long moduleId);
}
