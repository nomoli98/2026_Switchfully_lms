package com.application.lms.courseModule.service;

import com.application.lms.course.domain.Course;
import com.application.lms.course.repository.CourseRepository;
import com.application.lms.courseModule.domain.CourseModule;
import com.application.lms.courseModule.repository.CourseModuleRepository;
import com.application.lms.exception.ConflictException;
import com.application.lms.exception.notFound.CourseModuleNotFoundException;
import com.application.lms.exception.notFound.CourseNotFoundException;
import com.application.lms.exception.notFound.LearningModuleNotFoundException;
import com.application.lms.learningModule.domain.LearningModule;
import com.application.lms.learningModule.dtos.LearningModuleSummaryResponseDto;
import com.application.lms.learningModule.repository.LearningModuleRepository;
import com.application.lms.learningModule.service.LearningModuleService;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.validation.annotation.Validated;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;

@Transactional
@Service
@Validated
public class CourseModuleService {

    private final CourseModuleRepository courseModuleRepository;
    private final CourseRepository courseRepository;
    private final LearningModuleRepository learningModuleRepository;
    private final LearningModuleService learningModuleService;

    public CourseModuleService(CourseModuleRepository courseModuleRepository,
                               CourseRepository courseRepository,
                               LearningModuleRepository learningModuleRepository,
                               LearningModuleService learningModuleService) {
        this.courseModuleRepository = courseModuleRepository;
        this.courseRepository = courseRepository;
        this.learningModuleRepository = learningModuleRepository;
        this.learningModuleService = learningModuleService;
    }

    @PreAuthorize("hasAuthority('coach')")
    public List<LearningModuleSummaryResponseDto> assignModules(Long courseId, List<Long> moduleIds) {
        Course course = courseRepository.findById(courseId)
                .orElseThrow(() -> new CourseNotFoundException(courseId));

        List<LearningModule> modulesToAssign = new ArrayList<>();
        for (Long moduleId : new LinkedHashSet<>(moduleIds)) {
            LearningModule module = learningModuleRepository.findById(moduleId)
                    .orElseThrow(() -> new LearningModuleNotFoundException(moduleId));
            if (courseModuleRepository.existsByCourse_IdAndLearningModule_Id(courseId, moduleId)) {
                throw new ConflictException("Module " + moduleId + " is already assigned to course " + courseId);
            }
            modulesToAssign.add(module);
        }

        long position = courseModuleRepository.countByCourse_Id(courseId);
        for (LearningModule module : modulesToAssign) {
            position++;
            courseModuleRepository.save(new CourseModule(course, module, position));
        }

        return learningModuleService.getAllLearningModulesByCourse(courseId);
    }

    @PreAuthorize("hasAuthority('coach')")
    public void removeModule(Long courseId, Long moduleId) {
        if (!courseRepository.existsById(courseId)) {
            throw new CourseNotFoundException(courseId);
        }
        CourseModule courseModule = courseModuleRepository.findByCourse_IdAndLearningModule_Id(courseId, moduleId)
                .orElseThrow(() -> new CourseModuleNotFoundException(courseId, moduleId));
        courseModuleRepository.delete(courseModule);

        List<CourseModule> remaining = courseModuleRepository.findAllByCourse_IdOrderByPositionAsc(courseId);
        for (int index = 0; index < remaining.size(); index++) {
            remaining.get(index).moveTo(index + 1L);
        }
    }
}