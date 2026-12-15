package com.application.lms.codelabProgress.dtos;

import com.application.lms.codelabProgress.domain.CodelabProgressStatusEnum;
import jakarta.validation.constraints.NotNull;

public record CodelabProgressUpdateRequestDto(
        @NotNull
        CodelabProgressStatusEnum statusEnum
) {
}
