package com.application.lms.subModule.dtos;

public record SubModuleSummaryResponseDto(
        Long id,
        String name,
        Long codelabCount,
        Long position
) {
}
