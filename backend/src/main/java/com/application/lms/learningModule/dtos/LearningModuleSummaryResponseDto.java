package com.application.lms.learningModule.dtos;

public record LearningModuleSummaryResponseDto(
        Long id,
        String name,
        Long subModuleCount,
        Integer position
) {
}
