package com.application.lms.schoolClassCoach.dtos;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;

import java.util.List;

public record AssignCoachesRequestDto(
        @NotEmpty List<@NotBlank String> keycloakIds
) {
}