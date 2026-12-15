package com.application.lms.classEnrollment.repository;

import com.application.lms.classEnrollment.domain.ClassEnrollment;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public interface ClassEnrollmentRepository extends JpaRepository<ClassEnrollment, Long> {

    Long countBySchoolClass_IdAndLeftAtIsNull(Long classId);

    Optional<ClassEnrollment> findByStudent_KeycloakIdAndLeftAtIsNull(String keycloakId);

    Optional<ClassEnrollment> findByStudent_KeycloakId(String keycloakId);

    @EntityGraph(attributePaths = "student")
    List<ClassEnrollment> findAllBySchoolClass_IdAndLeftAtIsNull(Long classId);

    @EntityGraph(attributePaths = "schoolClass")
    List<ClassEnrollment> findAllByStudent_KeycloakId(String keycloakId);

    /** Newest enrollment first. */
    @EntityGraph(attributePaths = "schoolClass")
    List<ClassEnrollment> findAllByStudent_IdOrderByIdDesc(Long studentId);

    @EntityGraph(attributePaths = "schoolClass")
    List<ClassEnrollment> findAllBySchoolClass_EndDateBeforeAndFinalAverageIsNull(LocalDate date);
}
