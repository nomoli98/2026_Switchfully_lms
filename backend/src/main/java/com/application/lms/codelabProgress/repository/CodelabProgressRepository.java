package com.application.lms.codelabProgress.repository;

import com.application.lms.codelabProgress.domain.CodelabProgress;
import com.application.lms.codelabProgress.domain.CodelabProgressStatusEnum;
import com.application.lms.codelabProgress.dtos.StudentSubModuleDoneCount;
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

    Optional<CodelabProgress> findByCodelab_IdAndClassEnrollment_Student_KeycloakIdAndClassEnrollment_LeftAtIsNull(
            Long codelabId, String studentKeycloakId);
}
