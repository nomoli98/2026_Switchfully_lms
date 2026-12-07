package com.application.lms.subModule.mapper;

import com.application.lms.subModule.domain.SubModule;
import com.application.lms.subModule.dtos.SubModuleRequestDto;
import com.application.lms.subModule.dtos.SubModuleResponseDto;
import com.application.lms.subModule.dtos.SubModuleSummaryResponseDto;
import org.springframework.stereotype.Component;

@Component
public class SubModuleMapper {

    public SubModuleResponseDto toDto(SubModule subModule) {
        return new SubModuleResponseDto(
                subModule.getId(),
                subModule.getName(),
                subModule.getPosition()
        );
    }

    public SubModuleSummaryResponseDto toSummaryDto(SubModule subModule,
                                                    Long codelabCount,
                                                    Integer position) {
        return new SubModuleSummaryResponseDto(
                subModule.getId(),
                subModule.getName(),
                codelabCount,
                position
        );
    }

    public SubModule toDomain(SubModuleRequestDto subModuleRequestDto) {
        return new SubModule(
                subModuleRequestDto.name()
        );
    }
}
