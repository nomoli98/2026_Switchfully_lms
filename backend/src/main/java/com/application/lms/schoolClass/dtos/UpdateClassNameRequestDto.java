package com.application.lms.schoolClass.dtos;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record UpdateClassNameRequestDto(
        @NotBlank
        @Size(max = 100)
        String name) {
}
