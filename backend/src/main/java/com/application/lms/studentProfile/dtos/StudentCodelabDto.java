package com.application.lms.studentProfile.dtos;

import com.application.lms.codelabProgress.domain.CodelabProgressStatusEnum;

import java.time.LocalDateTime;

/**
 * progressId is the id to update the status with, null when there is no progress row yet.
 * A codelab without a progress row is not started, and a not started codelab has no activity date.
 */
public record StudentCodelabDto(Long id, Long progressId, String name,
                                CodelabProgressStatusEnum status, LocalDateTime lastActivityAt) {
    public StudentCodelabDto {
        if (status == null) {
            status = CodelabProgressStatusEnum.NOT_STARTED;
        }
        if (status == CodelabProgressStatusEnum.NOT_STARTED) {
            lastActivityAt = null;
        }
    }
}
