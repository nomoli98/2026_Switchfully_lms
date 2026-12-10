package com.application.lms.subModule.mapper;

import com.application.lms.learningModule.domain.LearningModule;
import com.application.lms.learningModule.dtos.LearningModuleListingResponseDto;
import com.application.lms.subModule.domain.SubModule;
import com.application.lms.subModule.dtos.SubModuleListingResponseDto;
import com.application.lms.subModule.dtos.SubModuleRequestDto;
import com.application.lms.subModule.dtos.SubModuleResponseDto;
import com.application.lms.subModule.dtos.SubModuleSummaryResponseDto;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
public class SubModuleMapper {

    public SubModuleResponseDto toDto(SubModule subModule) {
        return new SubModuleResponseDto(
                subModule.getId(),
                subModule.getName(),
                subModule.getPosition()
        );
    }

    public List<SubModuleResponseDto> toDto(List<SubModule> subModules) {
        return subModules.stream()
                         .map(this::toDto)
                         .toList();
    }

    public SubModuleSummaryResponseDto toSummaryDto(SubModule subModule,
                                                    Long codelabCount,
                                                    Long position) {
        return new SubModuleSummaryResponseDto(
                subModule.getId(),
                subModule.getName(),
                codelabCount,
                position
        );
    }

    public SubModule toDomain(SubModuleRequestDto subModuleRequestDto, LearningModule module, Long position) {
        return new SubModule(
                subModuleRequestDto.name(),
                module,
                position
        );
    }

    public SubModuleListingResponseDto toListingDto(SubModule subModule,
                                                    Long codelabCount) {

        return new SubModuleListingResponseDto(
                subModule.getId(),
                subModule.getName(),
                codelabCount
        );
    }
}
