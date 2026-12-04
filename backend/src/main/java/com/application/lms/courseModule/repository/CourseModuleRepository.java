package com.application.lms.courseModule.repository;

import com.application.lms.courseModule.domain.CourseModule;
import org.springframework.data.jpa.repository.JpaRepository;

public interface CourseModuleRepository extends JpaRepository<CourseModule, Long> {
    Long countByCourse_Id(Long id);
}
