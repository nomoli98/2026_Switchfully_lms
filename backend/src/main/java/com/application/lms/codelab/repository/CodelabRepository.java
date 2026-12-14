package com.application.lms.codelab.repository;

import com.application.lms.codelab.domain.Codelab;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface CodelabRepository extends JpaRepository<Codelab, Long> {
    Long countBySubModuleId(Long subModuleId);

    List<Codelab> findAllBySubModule_IdOrderByPosition(Long subModuleId);

    List<Codelab> findAllBySubModuleIsNullOrderByNameAsc();

    List<Codelab> findAllByNameContainingIgnoreCaseOrderByNameAsc(String name);
}
