package com.application.lms.course.repository;

import com.application.lms.course.domain.Course;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface CourseRepository extends JpaRepository<Course, Long> {
    List<Course> getAllByClassesId(Long id);
}
