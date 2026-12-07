package com.application.lms.subModule.dtos;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record UpdateSubModuleNameRequestDto(
        @NotBlank
        @Size(max = 100) String name
) {
}
