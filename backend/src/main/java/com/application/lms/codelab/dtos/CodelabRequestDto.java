package com.application.lms.codelab.dtos;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

public record CodelabRequestDto(
        @NotBlank @Size(max = 100) String name,
        @NotNull @Positive Long subModuleId) {
}
