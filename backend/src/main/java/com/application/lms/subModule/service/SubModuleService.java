package com.application.lms.subModule.service;

import com.application.lms.codelab.repository.CodelabRepository;
import com.application.lms.exception.ConflictException;
import com.application.lms.exception.notFound.LearningModuleNotFoundException;
import com.application.lms.exception.notFound.SubModuleNotFoundException;
import com.application.lms.exception.notFound.SubModuleNotInModuleException;
import com.application.lms.learningModule.domain.LearningModule;
import com.application.lms.learningModule.repository.LearningModuleRepository;
import com.application.lms.subModule.domain.SubModule;
import com.application.lms.subModule.dtos.*;
import com.application.lms.subModule.mapper.SubModuleMapper;
import com.application.lms.subModule.repository.SubModuleRepository;
import org.springframework.data.domain.Sort;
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

    @PreAuthorize("hasAnyAuthority('coach', 'student')")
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

    @PreAuthorize("hasAuthority('coach')")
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

    @PreAuthorize("hasAnyAuthority('coach', 'student')")
    public SubModuleResponseDto getSubModuleById(Long subModuleId) {
        SubModule subModule = findById(subModuleId);
        return subModuleMapper.toDto(subModule);
    }

    @PreAuthorize("hasAuthority('coach')")
    public SubModuleResponseDto updateSubModuleName(Long subModuleId, UpdateSubModuleNameRequestDto updateDto) {
        SubModule subModule = findById(subModuleId);
        subModule.changeName(updateDto.name().trim());
        return subModuleMapper.toDto(subModule);
    }

    private SubModule findById(Long subModuleId) {
        return subModuleRepository.findById(subModuleId)
                .orElseThrow(() -> new SubModuleNotFoundException(subModuleId));
    }

    @PreAuthorize("hasAuthority('coach')")
    public List<SubModuleResponseDto> getAllSubModules() {
        return subModuleMapper.toDto(subModuleRepository.findAll());
    }

    @PreAuthorize("hasAuthority('coach')")
    public List<SubModuleListingResponseDto> getAllSubModulesAsListing() {
        List<SubModule> subModules = subModuleRepository.findAll(Sort.by("name"));
        return subModules.stream()
                         .map((subModule -> subModuleMapper.toListingDto(
                                 subModule,
                                 codelabRepository.countBySubModuleId(
                                         subModule.getId())
                         )))
                         .toList();
    }

    @PreAuthorize("hasAuthority('coach')")
    public List<SubModuleSummaryResponseDto> getAvailableSubModules() {
        return subModuleRepository.findAllByModuleIsNullOrderByNameAsc()
                                  .stream()
                                  .map(subModule -> subModuleMapper.toSummaryDto(
                                          subModule,
                                          codelabRepository.countBySubModuleId(subModule.getId()),
                                          subModule.getPosition()))
                                  .toList();
    }

    @PreAuthorize("hasAuthority('coach')")
    public List<SubModuleSummaryResponseDto> assignSubModules(Long moduleId, AssignSubModulesRequestDto requestDto) {
        LearningModule learningModule = learningModuleRepository.findById(moduleId)
                                                                .orElseThrow(() -> new LearningModuleNotFoundException(moduleId));

        List<SubModule> subModulesToAssign = new ArrayList<>();
        for (Long subModuleId : new LinkedHashSet<>(requestDto.subModuleIds())) {
            SubModule subModule = findById(subModuleId);
            if (subModule.getModule() != null) {
                throw new ConflictException("Sub-module " + subModuleId + " is already assigned to a module");
            }
            subModulesToAssign.add(subModule);
        }

        long position = subModuleRepository.countByModule_Id(moduleId);
        for (SubModule subModule : subModulesToAssign) {
            subModule.assignTo(learningModule, ++position);
        }
        subModuleRepository.flush();

        return getAllSubModulesByLearningModule(moduleId);
    }

    @PreAuthorize("hasAuthority('coach')")
    public void unassignSubModule(Long moduleId, Long subModuleId) {
        if (!learningModuleRepository.existsById(moduleId)) {
            throw new LearningModuleNotFoundException(moduleId);
        }
        SubModule subModule = findById(subModuleId);
        if (subModule.getModule() == null || !subModule.getModule().getId().equals(moduleId)) {
            throw new SubModuleNotInModuleException(moduleId, subModuleId);
        }
        subModule.unassign();
        subModuleRepository.flush();

        List<SubModule> remaining = subModuleRepository.findAllByModuleIdOrderByPositionAsc(moduleId);
        for (int index = 0; index < remaining.size(); index++) {
            remaining.get(index).moveTo(index + 1L);
        }
    }
}
