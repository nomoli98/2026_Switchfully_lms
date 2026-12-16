package com.application.lms.learningModule.dtos;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record LearningModuleRequestDto(@NotBlank @Size(max = 100) String name) {
}