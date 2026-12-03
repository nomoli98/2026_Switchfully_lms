package com.application.lms.schoolClass.repository;

import com.application.lms.schoolClass.domain.SchoolClass;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface SchoolClassRepository extends JpaRepository<SchoolClass, Long> {

    List<SchoolClass> findAllByCoachesKeycloakId(String keycloakId);
}
