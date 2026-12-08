package com.application.lms.courseModule.dtos;

import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;

import java.util.List;

public record AssignModulesRequestDto(
        @NotEmpty List<@NotNull Long> moduleIds
) {
}