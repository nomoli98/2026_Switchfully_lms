package com.application.lms.schoolClass.repository;

import com.application.lms.schoolClass.domain.SchoolClass;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public interface SchoolClassRepository extends JpaRepository<SchoolClass, Long> {

    List<SchoolClass> findAllByCoachesKeycloakId(String keycloakId);

    boolean existsByCoaches_Id(Long coachId);

    List<SchoolClass> findAllByStartDateAfter(LocalDate startDateAfter);

    /**
     * Allows to use a SQL transaction here (SELECT ... FOR UPDATE)
     * So when 2 coaches want to remove the last coach at the same type
     * they can't do it at the same time, the second has to wait the end of transaction
     */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    Optional<SchoolClass> findLockedById(Long id);

}
