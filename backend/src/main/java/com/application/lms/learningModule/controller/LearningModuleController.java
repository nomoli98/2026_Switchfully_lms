package com.application.lms.learningModule.controller;

import com.application.lms.learningModule.dtos.*;
import com.application.lms.learningModule.service.LearningModuleService;
import jakarta.validation.Valid;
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

    @GetMapping(path = "/courses/{id}", produces = "application/json")
    public List<LearningModuleSummaryResponseDto> getAllLearningModulesByCourse(@PathVariable("id") Long courseId) {
        return learningModuleService.getAllLearningModulesByCourse(courseId);
    }

    @GetMapping(produces = "application/json")
    public List<LearningModuleResponseDto> getAllLearningModules() {
        return learningModuleService.getAllLearningModules();
    }

    @GetMapping(path = "/all", produces = "application/json")
    public List<LearningModuleListingResponseDto> getAllLearningModulesAsListing() {
        return learningModuleService.getAllLearningModulesAsListing();
    }

    @PostMapping(consumes = "application/json", produces = "application/json")
    @ResponseStatus(HttpStatus.CREATED)
    public LearningModuleResponseDto createLearningModule(@Valid @RequestBody LearningModuleRequestDto requestDto) {
        return learningModuleService.createLearningModule(requestDto);
    }

    @GetMapping(path = "/{id}", produces = "application/json")
    public LearningModuleResponseDto getLearningModule(@PathVariable("id") Long learningModuleId) {
        return learningModuleService.getLearningModuleById(learningModuleId);
    }

    @PutMapping(path = "/{id}", produces = "application/json", consumes = "application/json")
    public LearningModuleResponseDto updateLearningModule(@PathVariable("id") Long learningModuleId,
                                                          @Valid @RequestBody UpdateLearningModuleNameRequestDto updateDto) {
        return learningModuleService.updateLearningModule(learningModuleId, updateDto);
    }
}