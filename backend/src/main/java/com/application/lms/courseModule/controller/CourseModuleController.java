package com.application.lms.courseModule.controller;

import com.application.lms.courseModule.dtos.AssignModulesRequestDto;
import com.application.lms.courseModule.service.CourseModuleService;
import com.application.lms.learningModule.dtos.LearningModuleSummaryResponseDto;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping(path = "course/{courseId}/modules")
public class CourseModuleController {

    private final CourseModuleService courseModuleService;

    public CourseModuleController(CourseModuleService courseModuleService) {
        this.courseModuleService = courseModuleService;
    }

    @PostMapping(consumes = "application/json", produces = "application/json")
    @PreAuthorize("hasAuthority('coach')")
    @ResponseStatus(HttpStatus.CREATED)
    public List<LearningModuleSummaryResponseDto> assignModules(@PathVariable("courseId") Long courseId,
                                                                @Valid @RequestBody AssignModulesRequestDto requestDto) {
        return courseModuleService.assignModules(courseId, requestDto.moduleIds());
    }

    @DeleteMapping(path = "/{moduleId}")
    @PreAuthorize("hasAuthority('coach')")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void removeModule(@PathVariable("courseId") Long courseId,
                             @PathVariable("moduleId") Long moduleId) {
        courseModuleService.removeModule(courseId, moduleId);
    }
}
