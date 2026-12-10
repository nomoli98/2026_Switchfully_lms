package com.application.lms.learningModule.service;

import com.application.lms.courseModule.domain.CourseModule;
import com.application.lms.courseModule.repository.CourseModuleRepository;
import com.application.lms.exception.notFound.LearningModuleNotFoundException;
import com.application.lms.learningModule.domain.LearningModule;
import com.application.lms.learningModule.dtos.*;
import com.application.lms.learningModule.mapper.LearningModuleMapper;
import com.application.lms.learningModule.repository.LearningModuleRepository;
import com.application.lms.subModule.repository.SubModuleRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;

@Transactional
@Service
public class LearningModuleService {

    private final LearningModuleRepository learningModuleRepository;
    private final CourseModuleRepository courseModuleRepository;
    private final SubModuleRepository subModuleRepository;
    private final LearningModuleMapper learningModuleMapper;


    public LearningModuleService(LearningModuleRepository learningModuleRepository,
                                 CourseModuleRepository courseModuleRepository,
                                 SubModuleRepository subModuleRepository,
                                 LearningModuleMapper learningModuleMapper) {
        this.learningModuleRepository = learningModuleRepository;
        this.courseModuleRepository = courseModuleRepository;
        this.subModuleRepository = subModuleRepository;
        this.learningModuleMapper = learningModuleMapper;
    }

    public List<LearningModuleSummaryResponseDto> getAllLearningModulesByCourse(Long courseId) {
        List<CourseModule> courseModules = courseModuleRepository.findAllByCourse_IdOrderByPositionAsc(courseId);
        List<LearningModuleSummaryResponseDto> responseLearningModules = new ArrayList<>();
        for (CourseModule courseModule : courseModules) {
            Long subModuleCount = subModuleRepository.countByModule_Id(courseModule.getLearningModule().getId());
            responseLearningModules.add(new LearningModuleSummaryResponseDto(
                    courseModule.getLearningModule().getId(),
                    courseModule.getLearningModule().getName(),
                    subModuleCount,
                    courseModule.getPosition()
            ));
        }
        return responseLearningModules;
    }

    @Transactional(readOnly = true)
    public List<LearningModuleResponseDto> getAllLearningModules() {
        return learningModuleMapper.toDto(learningModuleRepository.findAllByOrderByNameAsc());
    }

    @Transactional(readOnly = true)
    public List<LearningModuleListingResponseDto> getAllLearningModulesAsListing() {
        List<LearningModule> learningModules = learningModuleRepository.findAllByOrderByNameAsc();
        List<LearningModuleListingResponseDto> responseLearningModules = new ArrayList<>();
        for (LearningModule learningModule : learningModules) {
            Long subModuleCount = subModuleRepository.countByModule_Id(learningModule.getId());
            responseLearningModules.add(new LearningModuleListingResponseDto(
                    learningModule.getId(),
                    learningModule.getName(),
                    subModuleCount));
        }
        return responseLearningModules;
    }

    public LearningModuleResponseDto createLearningModule(LearningModuleRequestDto requestDto) {
        LearningModule newModule = learningModuleMapper.toDomain(requestDto);
        return learningModuleMapper.toDto(learningModuleRepository.save(newModule));
    }

    @Transactional(readOnly = true)
    public LearningModuleResponseDto getLearningModuleById(Long learningModuleId) {
        LearningModule learningModule = findById(learningModuleId);
        return learningModuleMapper.toDto(learningModule);
    }

    public LearningModuleResponseDto updateLearningModule(Long learningModuleId, UpdateLearningModuleNameRequestDto updateDto) {
        LearningModule learningModule = findById(learningModuleId);
        learningModule.changeName(updateDto.name().trim());
        return learningModuleMapper.toDto(learningModule);
    }

    private LearningModule findById(Long learningModuleId) {
        return learningModuleRepository.findById(learningModuleId)
                .orElseThrow(() -> new LearningModuleNotFoundException(learningModuleId));
    }
}
