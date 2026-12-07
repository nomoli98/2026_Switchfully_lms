package com.application.lms.courseModule.repository;

import com.application.lms.courseModule.domain.CourseModule;
import com.application.lms.learningModule.domain.LearningModule;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface CourseModuleRepository extends JpaRepository<CourseModule, Long> {
    Long countByCourse_Id(Long id);

    List<CourseModule> getAllByCourse_Id(Long courseId);
}
