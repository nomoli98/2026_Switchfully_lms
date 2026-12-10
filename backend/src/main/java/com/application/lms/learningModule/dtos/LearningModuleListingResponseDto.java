package com.application.lms.learningModule.dtos;

public record LearningModuleListingResponseDto (
        Long id,
        String name,
        Long subModuleCount
) {
}