package com.application.lms.subModule.repository;

import com.application.lms.subModule.domain.SubModule;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface SubModuleRepository extends JpaRepository<SubModule, Long> {

    Long countByModule_Id(Long id);

    List<SubModule> findAllByModuleIdOrderByPositionAsc(Long moduleId);

    /** Sub-modules that are not assigned to any module yet. */
    List<SubModule> findAllByModuleIsNullOrderByNameAsc();
}
