package com.application.lms.subModule.dtos;

import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;

import java.util.List;

public record AssignSubModulesRequestDto(
        @NotEmpty List<@NotNull Long> subModuleIds
) {
}
