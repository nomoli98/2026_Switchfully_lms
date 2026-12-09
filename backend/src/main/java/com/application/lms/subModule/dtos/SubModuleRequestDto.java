package com.application.lms.subModule.dtos;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;

public record SubModuleRequestDto(
        @NotBlank @Size(max = 100) String name,
        @NotNull @PositiveOrZero Long learningModuleId) {
}
