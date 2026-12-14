package com.application.lms.codelab.repository;

import com.application.lms.codelab.domain.Codelab;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface CodelabRepository extends JpaRepository<Codelab, Long> {
    Long countBySubModuleId(Long subModuleId);

    List<Codelab> findAllBySubModule_IdOrderByPosition(Long subModuleId);

    List<Codelab> findAllBySubModuleIsNullOrderByNameAsc();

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
}
