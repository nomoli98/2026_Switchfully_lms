package com.application.lms.learningModule.service;

import com.application.lms.course.domain.Course;
import com.application.lms.course.dtos.CourseRequestDto;
import com.application.lms.course.dtos.CourseResponseDto;
import com.application.lms.course.dtos.CourseSummaryResponseDto;
import com.application.lms.course.dtos.UpdateCourseNameRequestDto;
import com.application.lms.courseModule.domain.CourseModule;
import com.application.lms.courseModule.repository.CourseModuleRepository;
import com.application.lms.exception.notFound.CourseNotFoundException;
import com.application.lms.exception.notFound.LearningModuleNotFoundException;
import com.application.lms.learningModule.domain.LearningModule;
import com.application.lms.learningModule.dtos.LearningModuleRequestDto;
import com.application.lms.learningModule.dtos.LearningModuleResponseDto;
import com.application.lms.learningModule.dtos.LearningModuleSummaryResponseDto;
import com.application.lms.learningModule.dtos.UpdateLearningModuleNameRequestDto;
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
        List<CourseModule> courseModules = courseModuleRepository.getAllByCourse_Id(courseId);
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
