package com.application.lms.codelabProgress.dtos;

public record CodelabProgressResponseDto(
        Long progressId,
        Long studentId,
        Long classId,
        Long codelabId,
        String status
) {
}
