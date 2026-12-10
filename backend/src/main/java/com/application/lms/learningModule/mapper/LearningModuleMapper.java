package com.application.lms.learningModule.mapper;

import com.application.lms.learningModule.domain.LearningModule;
import com.application.lms.learningModule.dtos.LearningModuleListingResponseDto;
import com.application.lms.learningModule.dtos.LearningModuleRequestDto;
import com.application.lms.learningModule.dtos.LearningModuleResponseDto;
import com.application.lms.learningModule.dtos.LearningModuleSummaryResponseDto;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
public class LearningModuleMapper {

    public LearningModuleResponseDto toDto(LearningModule learningModule) {
        return new LearningModuleResponseDto(
                learningModule.getId(),
                learningModule.getName()
        );
    }

    public List<LearningModuleResponseDto> toDto(List<LearningModule> learningModules) {
        return learningModules.stream()
                .map(this::toDto)
                .toList();
    }

    public LearningModuleSummaryResponseDto toSummaryDto(LearningModule learningModule,
                                                         Long subModuleCount,
                                                         Long position) {

        return new LearningModuleSummaryResponseDto(
                learningModule.getId(),
                learningModule.getName(),
                subModuleCount,
                position
        );
    }

    public LearningModuleListingResponseDto toListingDto(LearningModule learningModule,
                                                         Long subModuleCount) {

        return new LearningModuleListingResponseDto(
                learningModule.getId(),
                learningModule.getName(),
                subModuleCount
        );
    }

    public LearningModule toDomain(LearningModuleRequestDto learningModuleRequestDto) {
        return new LearningModule(
                learningModuleRequestDto.name()
        );
    }
}