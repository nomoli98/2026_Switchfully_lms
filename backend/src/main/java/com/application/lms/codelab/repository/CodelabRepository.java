package com.application.lms.codelab.repository;

import com.application.lms.codelab.domain.Codelab;
import com.application.lms.codelabProgress.dtos.SubModuleCodelabCount;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface CodelabRepository extends JpaRepository<Codelab, Long> {
    Long countBySubModuleId(Long subModuleId);

    List<Codelab> findAllBySubModule_IdOrderByPosition(Long subModuleId);

    List<Codelab> findAllBySubModuleIsNullOrderByNameAsc();

    List<Codelab> findAllByNameContainingIgnoreCaseOrderByNameAsc(String name);

    @Query("""
       SELECT c
       FROM Codelab c
       JOIN c.subModule sm
       JOIN CourseModule cm ON cm.learningModule = sm.module
       JOIN SchoolClassCourse scc ON scc.courses = cm.course
       WHERE scc.classes.id = :schoolClassId
       ORDER BY scc.position, cm.position, sm.position, c.position
       """)
    List<Codelab> findAllBySchoolClassId(@Param("schoolClassId") Long schoolClassId);

    @Query("""
       SELECT new com.application.lms.codelabProgress.dtos.SubModuleCodelabCount(
           c.subModule.id, COUNT(c))
       FROM Codelab c
       WHERE c.subModule.module IN (
           SELECT cm.learningModule
           FROM CourseModule cm, SchoolClassCourse scc
           WHERE cm.course = scc.courses
             AND scc.classes.id = :classId
       )
       GROUP BY c.subModule.id
       """)
    List<SubModuleCodelabCount> countPerSubModuleInClass(@Param("classId") Long classId);
}
