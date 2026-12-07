package com.application.lms.learningModule.controller;

import com.application.lms.learningModule.dtos.LearningModuleRequestDto;
import com.application.lms.learningModule.dtos.LearningModuleResponseDto;
import com.application.lms.learningModule.dtos.LearningModuleSummaryResponseDto;
import com.application.lms.learningModule.service.LearningModuleService;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping(path = "modules")
public class LearningModuleController {
    private final LearningModuleService learningModuleService;

    public LearningModuleController(LearningModuleService learningModuleService) {
        this.learningModuleService = learningModuleService;
    }

    @GetMapping(path = "/modules/{id}", produces = "application/json")
    @PreAuthorize("hasAnyAuthority('coach', 'student')")
    public List<LearningModuleSummaryResponseDto> getAllLearningModulesByCourse(@PathVariable("id") Long courseId) {
        return learningModuleService.getAllLearningModulesByCourse(courseId);
    }

    @PostMapping(consumes = "application/json", produces = "application/json")
    @PreAuthorize("hasAuthority('coach')")
    @ResponseStatus(HttpStatus.CREATED)
    public LearningModuleResponseDto createLearningModule (@RequestBody LearningModuleRequestDto requestDto) {
        return learningModuleService.createLearningModule(requestDto);
    }
}
