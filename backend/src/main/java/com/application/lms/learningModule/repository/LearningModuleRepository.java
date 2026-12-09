package com.application.lms.learningModule.repository;

import com.application.lms.learningModule.domain.LearningModule;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface LearningModuleRepository extends JpaRepository<LearningModule, Long> {
    List<LearningModule> findAllByOrderByNameAsc();

}
