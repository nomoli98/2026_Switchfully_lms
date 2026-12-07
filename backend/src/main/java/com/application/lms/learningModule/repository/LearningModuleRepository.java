package com.application.lms.learningModule.repository;

import com.application.lms.learningModule.domain.LearningModule;
import org.springframework.data.jpa.repository.JpaRepository;

public interface LearningModuleRepository extends JpaRepository<LearningModule, Long> {

}
