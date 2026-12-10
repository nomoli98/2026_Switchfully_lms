package com.application.lms.codelab.dtos;

import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;

import java.util.List;

public record AssignCodelabsRequestDto(
        @NotEmpty List<@NotNull Long> codelabIds
) {
}
