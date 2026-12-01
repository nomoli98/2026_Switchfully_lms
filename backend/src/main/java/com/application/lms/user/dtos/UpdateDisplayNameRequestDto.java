package com.application.lms.user.dtos;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record UpdateDisplayNameRequestDto(
        @NotBlank @Size(max = 100) String displayName) {
}