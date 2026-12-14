package com.application.lms.schoolClassCourse.repository;

import com.application.lms.codelabProgress.dtos.ClassStructureRow;
import com.application.lms.course.domain.Course;
import com.application.lms.schoolClassCourse.domain.SchoolClassCourse;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface SchoolClassCourseRepository extends JpaRepository<SchoolClassCourse, Long> {
    Long countByClasses_Id(Long classesId);

    @Query("""
           SELECT scc.courses
           FROM SchoolClassCourse scc
           WHERE scc.classes.id = :classId
           ORDER BY scc.position
           """)
    List<Course> getAllByClassesId(@Param("classId") Long classId);

    boolean existsByClasses_IdAndCourses_Id(Long classId, Long courseId);

    @Query("SELECT COALESCE(MAX(scc.position), 0) FROM SchoolClassCourse scc WHERE scc.classes.id = :classId")
    Long findMaxPosition(@Param("classId") Long classId);

    @Query("""
           SELECT c
           FROM Course c
           WHERE NOT EXISTS (
               SELECT 1
               FROM SchoolClassCourse scc
               WHERE scc.courses = c
                 AND scc.classes.id = :classId
           )
           ORDER BY c.name
           """)
    List<Course> findAllNotLinkedToClass(@Param("classId") Long classId);

    SchoolClassCourse findByClasses_IdAndCourses_Id(Long classesId, Long coursesId);

    @Query("""
       SELECT new com.application.lms.codelabProgress.dtos.ClassStructureRow(
           c.id, c.name, m.id, m.name, sm.id, sm.name)
       FROM SchoolClassCourse scc
       JOIN scc.courses c
       LEFT JOIN CourseModule cm ON cm.course = c
       LEFT JOIN cm.learningModule m
       LEFT JOIN SubModule sm ON sm.module = m
       WHERE scc.classes.id = :classId
       ORDER BY scc.position, cm.position, sm.position
       """)
    List<ClassStructureRow> findStructureOfClass(@Param("classId") Long classId);
}
