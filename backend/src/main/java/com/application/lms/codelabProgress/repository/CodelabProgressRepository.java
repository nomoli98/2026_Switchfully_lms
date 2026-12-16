package com.application.lms.codelabProgress.repository;

import com.application.lms.codelabProgress.domain.CodelabProgress;
import com.application.lms.codelabProgress.domain.CodelabProgressStatusEnum;
import com.application.lms.codelabProgress.dtos.StudentSubModuleDoneCount;
import com.application.lms.studentProfile.dtos.StudentCodelabDto;
import com.application.lms.studentProfile.dtos.SubModuleActivity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface CodelabProgressRepository extends JpaRepository<CodelabProgress, Long> {
    List<CodelabProgress> getAllByClassEnrollment_SchoolClass_IdAndClassEnrollment_LeftAtIsNull(Long classEnrollmentSchoolClassId);

    List<CodelabProgress> getAllByClassEnrollment_Student_Id(Long classEnrollmentStudentId);

    List<CodelabProgress> getAllByClassEnrollment_Student_KeycloakId(String classEnrollmentStudentKeycloakId);

    List<CodelabProgress> getAllByClassEnrollment_SchoolClass_Coaches_IdAndClassEnrollment_LeftAtIsNull(
            Long coachId);

    List<CodelabProgress> findDistinctByClassEnrollment_SchoolClass_Coaches_KeycloakIdAndClassEnrollment_LeftAtIsNull(String keycloakId);

    List<CodelabProgress> getAllByCodelab_IdAndClassEnrollment_LeftAtIsNullOrderByClassEnrollment_SchoolClass_NameAsc(
            Long codelabId);

    @Query("""
            SELECT new com.application.lms.codelabProgress.dtos.StudentSubModuleDoneCount(
                e.student.id, c.subModule.id, COUNT(cp))
            FROM CodelabProgress cp
            JOIN cp.classEnrollment e
            JOIN cp.codelab c
            WHERE e.schoolClass.id = :classId
              AND e.leftAt IS NULL
              AND cp.status = :status
            GROUP BY e.student.id, c.subModule.id
            """)
    List<StudentSubModuleDoneCount> countPerStudentAndSubModule(@Param("classId") Long classId,
                                                                @Param("status") CodelabProgressStatusEnum status);

    @Query("""
            SELECT new com.application.lms.codelabProgress.dtos.StudentSubModuleDoneCount(
                e.student.id, c.subModule.id, COUNT(cp))
            FROM CodelabProgress cp
            JOIN cp.classEnrollment e
            JOIN cp.codelab c
            WHERE e.schoolClass.id = :classId
              AND e.student.id = :studentId
              AND e.leftAt IS NULL
              AND cp.status = :status
            GROUP BY e.student.id, c.subModule.id
            """)
    List<StudentSubModuleDoneCount> countPerSubModuleForStudent(@Param("classId") Long classId,
                                                                @Param("studentId") Long studentId,
                                                                @Param("status") CodelabProgressStatusEnum status);

    /** Codelabs with this status in one enrollment, only counting codelabs that are in the class. */
    @Query("""
       SELECT COUNT(cp)
       FROM CodelabProgress cp
       JOIN cp.codelab c
       WHERE cp.classEnrollment.id = :enrollmentId
         AND cp.status = :status
         AND c.subModule.module IN (
             SELECT cm.learningModule
             FROM CourseModule cm, SchoolClassCourse scc
             WHERE cm.course = scc.courses
               AND scc.classes.id = :classId
         )
       """)
    long countInClassForEnrollment(@Param("enrollmentId") Long enrollmentId,
                                   @Param("classId") Long classId,
                                   @Param("status") CodelabProgressStatusEnum status);

    /** Last change per submodule. Not started codelabs are left out: their date is the day of the enrollment. */
    @Query("""
       SELECT new com.application.lms.studentProfile.dtos.SubModuleActivity(
           c.subModule.id, MAX(cp.updatedAt))
       FROM CodelabProgress cp
       JOIN cp.codelab c
       WHERE cp.classEnrollment.id = :enrollmentId
         AND c.subModule IS NOT NULL
         AND cp.status <> com.application.lms.codelabProgress.domain.CodelabProgressStatusEnum.NOT_STARTED
       GROUP BY c.subModule.id
       """)
    List<SubModuleActivity> findLastActivityPerSubModule(@Param("enrollmentId") Long enrollmentId);

    /** Every codelab of the submodule, also the ones without a progress row. */
    @Query("""
       SELECT new com.application.lms.studentProfile.dtos.StudentCodelabDto(
           c.id, cp.id, c.name, cp.status, cp.updatedAt)
       FROM Codelab c
       LEFT JOIN CodelabProgress cp ON cp.codelab = c AND cp.classEnrollment.id = :enrollmentId
       WHERE c.subModule.id = :subModuleId
       ORDER BY c.position
       """)
    List<StudentCodelabDto> findCodelabsOfSubModule(@Param("enrollmentId") Long enrollmentId,
                                                    @Param("subModuleId") Long subModuleId);

    Optional<CodelabProgress> findByCodelab_IdAndClassEnrollment_Student_KeycloakIdAndClassEnrollment_LeftAtIsNull(
            Long codelabId, String studentKeycloakId);
}
