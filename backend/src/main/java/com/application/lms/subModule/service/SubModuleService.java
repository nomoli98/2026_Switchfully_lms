package com.application.lms.subModule.service;

import com.application.lms.codelab.repository.CodelabRepository;
import com.application.lms.learningModule.repository.LearningModuleRepository;
import com.application.lms.subModule.mapper.SubModuleMapper;
import com.application.lms.subModule.repository.SubModuleRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Transactional
@Service
public class SubModuleService {

    private final SubModuleRepository subModuleRepository;
    private final LearningModuleRepository learningModuleRepository;
    private final CodelabRepository codelabRepository;
    private final SubModuleMapper subModuleMapper;

    public SubModuleService(SubModuleRepository subModuleRepository,
                            LearningModuleRepository learningModuleRepository,
                            CodelabRepository codelabRepository,
                            SubModuleMapper subModuleMapper) {
        this.subModuleRepository = subModuleRepository;
        this.learningModuleRepository = learningModuleRepository;
        this.codelabRepository = codelabRepository;
        this.subModuleMapper = subModuleMapper;
    }
}
