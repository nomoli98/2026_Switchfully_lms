package com.application.lms.classEnrollment.repository;

import com.application.lms.classEnrollment.domain.ClassEnrollment;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface ClassEnrollmentRepository extends JpaRepository<ClassEnrollment, Long> {

    Long countBySchoolClass_IdAndLeftAtIsNull(Long classId);

    Optional<ClassEnrollment> findByStudent_KeycloakIdAndLeftAtIsNull(String keycloakId);

    List<ClassEnrollment> findAllBySchoolClass_IdAndLeftAtIsNull(Long classId);
}
