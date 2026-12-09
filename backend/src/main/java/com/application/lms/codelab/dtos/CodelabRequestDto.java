package com.application.lms.codelab.dtos;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;

public record CodelabRequestDto(
        @NotBlank @Size(max = 100) String name,
        @PositiveOrZero Long subModuleId) {
}
