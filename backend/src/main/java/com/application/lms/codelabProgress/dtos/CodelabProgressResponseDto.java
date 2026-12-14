package com.application.lms.codelabProgress.dtos;

public record CodelabProgressResponseDto(
        Long studentId,
        Long classId,
        Long codelabId,
        String status
) {
}
