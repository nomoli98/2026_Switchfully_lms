package com.application.lms.subModule.controller;

import com.application.lms.subModule.dtos.AssignSubModulesRequestDto;
import com.application.lms.subModule.dtos.SubModuleRequestDto;
import com.application.lms.subModule.dtos.SubModuleResponseDto;
import com.application.lms.subModule.dtos.SubModuleSummaryResponseDto;
import com.application.lms.subModule.dtos.UpdateSubModuleNameRequestDto;
import com.application.lms.subModule.service.SubModuleService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping(path = "submodules")
public class SubModuleController {
    private final SubModuleService subModuleService;

    public SubModuleController(SubModuleService subModuleService) {
        this.subModuleService = subModuleService;
    }

    @GetMapping(path = "/modules/{id}", produces = "application/json")
    @PreAuthorize("hasAnyAuthority('coach', 'student')")
    public List<SubModuleSummaryResponseDto> getAllSubModulesByLearningModule(@PathVariable("id") Long learningModuleId) {
        return subModuleService.getAllSubModulesByLearningModule(learningModuleId);
    }

    @GetMapping(produces = "application/json")
    @PreAuthorize("hasAuthority('coach')")
    public List<SubModuleResponseDto> getAllSubModules() {
        return subModuleService.getAllSubModules();
    }

    @PostMapping(consumes = "application/json", produces = "application/json")
    @PreAuthorize("hasAuthority('coach')")
    @ResponseStatus(HttpStatus.CREATED)
    public SubModuleResponseDto createSubModule(@Valid @RequestBody SubModuleRequestDto requestDto) {
        return subModuleService.createSubModule(requestDto);
    }

    @GetMapping(path = "/{id}", produces = "application/json")
    @PreAuthorize("hasAnyAuthority('coach', 'student')")
    public SubModuleResponseDto getSubModule(@PathVariable("id") Long subModuleId) {
        return subModuleService.getSubModuleById(subModuleId);
    }

    @PutMapping(path = "/{id}", produces = "application/json", consumes = "application/json")
    @PreAuthorize("hasAuthority('coach')")
    public SubModuleResponseDto updateSubModule(@PathVariable("id") Long subModuleId,
                                                @Valid @RequestBody UpdateSubModuleNameRequestDto updateDto) {
        return subModuleService.updateSubModuleName(subModuleId, updateDto);
    }

    @GetMapping(path = "/available", produces = "application/json")
    @PreAuthorize("hasAuthority('coach')")
    public List<SubModuleSummaryResponseDto> getAvailableSubModules() {
        return subModuleService.getAvailableSubModules();
    }

    @PostMapping(path = "/modules/{moduleId}", consumes = "application/json", produces = "application/json")
    @PreAuthorize("hasAuthority('coach')")
    @ResponseStatus(HttpStatus.CREATED)
    public List<SubModuleSummaryResponseDto> assignSubModules(@PathVariable("moduleId") Long moduleId,
                                                              @Valid @RequestBody AssignSubModulesRequestDto requestDto) {
        return subModuleService.assignSubModules(moduleId, requestDto);
    }

    @DeleteMapping(path = "/modules/{moduleId}/{subModuleId}")
    @PreAuthorize("hasAuthority('coach')")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void unassignSubModule(@PathVariable("moduleId") Long moduleId,
                                  @PathVariable("subModuleId") Long subModuleId) {
        subModuleService.unassignSubModule(moduleId, subModuleId);
    }
}
