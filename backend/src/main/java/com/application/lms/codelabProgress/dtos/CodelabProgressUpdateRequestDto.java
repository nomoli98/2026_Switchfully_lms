package com.application.lms.codelabProgress.dtos;

import com.application.lms.codelabProgress.domain.CodelabProgressStatusEnum;

public record CodelabProgressUpdateRequestDto(
        CodelabProgressStatusEnum statusEnum
) {
}
