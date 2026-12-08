package com.application.lms.courseModule.repository;

import com.application.lms.courseModule.domain.CourseModule;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface CourseModuleRepository extends JpaRepository<CourseModule, Long> {

    Long countByCourse_Id(Long courseId);

    List<CourseModule> findAllByCourse_IdOrderByPositionAsc(Long courseId);

    boolean existsByCourse_IdAndLearningModule_Id(Long courseId, Long moduleId);

    Optional<CourseModule> findByCourse_IdAndLearningModule_Id(Long courseId, Long moduleId);
}