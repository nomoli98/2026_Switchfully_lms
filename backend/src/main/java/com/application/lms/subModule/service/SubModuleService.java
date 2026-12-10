package com.application.lms.subModule.service;

import com.application.lms.codelab.repository.CodelabRepository;
import com.application.lms.exception.notFound.LearningModuleNotFoundException;
import com.application.lms.exception.notFound.SubModuleNotFoundException;
import com.application.lms.learningModule.domain.LearningModule;
import com.application.lms.learningModule.repository.LearningModuleRepository;
import com.application.lms.subModule.domain.SubModule;
import com.application.lms.subModule.dtos.SubModuleRequestDto;
import com.application.lms.subModule.dtos.SubModuleResponseDto;
import com.application.lms.subModule.dtos.SubModuleSummaryResponseDto;
import com.application.lms.subModule.dtos.UpdateSubModuleNameRequestDto;
import com.application.lms.subModule.mapper.SubModuleMapper;
import com.application.lms.subModule.repository.SubModuleRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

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

    public List<SubModuleSummaryResponseDto> getAllSubModulesByLearningModule(Long moduleId) {
        List<SubModule> subModules = subModuleRepository.findAllByModuleIdOrderByPositionAsc(moduleId);
        return subModules.stream()
                .map((subModule -> subModuleMapper.toSummaryDto(
                        subModule,
                        codelabRepository.countBySubModuleId(
                                subModule.getId()),
                        subModule.getPosition()
                )))
                .toList();
    }

    public SubModuleResponseDto createSubModule(SubModuleRequestDto requestDto) {
        LearningModule learningModule;
        Long position;
        if (requestDto.learningModuleId() > 0) {
            learningModule = learningModuleRepository.findById(requestDto.learningModuleId())
                    .orElseThrow(() -> new LearningModuleNotFoundException(
                            requestDto.learningModuleId()));
            position = subModuleRepository.countByModule_Id(requestDto.learningModuleId()) + 1;
        } else {
            learningModule = null;
            position = null;
        }
        SubModule newSubModule = subModuleMapper.toDomain(requestDto, learningModule, position);
        return subModuleMapper.toDto(subModuleRepository.save(newSubModule));
    }

    public SubModuleResponseDto getSubModuleById(Long subModuleId) {
        SubModule subModule = findById(subModuleId);
        return subModuleMapper.toDto(subModule);
    }

    public SubModuleResponseDto updateSubModuleName(Long subModuleId, UpdateSubModuleNameRequestDto updateDto) {
        SubModule subModule = findById(subModuleId);
        subModule.changeName(updateDto.name().trim());
        return subModuleMapper.toDto(subModule);
    }

    private SubModule findById(Long subModuleId) {
        return subModuleRepository.findById(subModuleId)
                .orElseThrow(() -> new SubModuleNotFoundException(subModuleId));
    }

    public List<SubModuleResponseDto> getAllSubModules() {
        return subModuleMapper.toDto(subModuleRepository.findAll());
    }
}
