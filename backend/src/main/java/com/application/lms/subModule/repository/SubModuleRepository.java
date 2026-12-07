package com.application.lms.subModule.repository;

import com.application.lms.subModule.domain.SubModule;
import org.springframework.data.jpa.repository.JpaRepository;

public interface SubModuleRepository extends JpaRepository<SubModule, Long> {

    Long countByModule_Id(Long id);
}
