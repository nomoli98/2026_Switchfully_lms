package com.application.lms.codelabProgress.repository;

import com.application.lms.codelabProgress.domain.CodelabProgress;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface CodelabProgressRepository extends JpaRepository<CodelabProgress, Long> {
    List<CodelabProgress> getAllByClassEnrollment_SchoolClass_IdAndClassEnrollment_LeftAtIsNull(Long classEnrollmentSchoolClassId);

    List<CodelabProgress> getAllByClassEnrollment_Student_Id(Long classEnrollmentStudentId);

    List<CodelabProgress> getAllByClassEnrollment_Student_KeycloakId(String classEnrollmentStudentKeycloakId);

    List<CodelabProgress> getAllByClassEnrollment_SchoolClass_Coaches_IdAndClassEnrollment_LeftAtIsNull(
            Long coachId);

    List<CodelabProgress> findDistinctByClassEnrollment_SchoolClass_Coaches_KeycloakIdAndClassEnrollment_LeftAtIsNull(String keycloakId);

    List<CodelabProgress> getAllByCodelab_IdAndClassEnrollment_LeftAtIsNullOrderByClassEnrollment_SchoolClass_NameAsc(
            Long codelabId);
}
