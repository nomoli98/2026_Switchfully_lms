package com.application.lms.codelab.dtos;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record UpdateCodelabNameRequestDto(
        @NotBlank
        @Size(max = 100) String name
) {
}
