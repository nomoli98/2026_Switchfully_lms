package com.application.lms.course.dtos;

public record CourseSummaryResponseDto(
        Long id,
        String name,
        Long moduleCount
) {
}
