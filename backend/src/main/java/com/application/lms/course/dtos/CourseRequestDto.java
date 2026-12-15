package com.application.lms.course.dtos;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record CourseRequestDto(
        @NotBlank
        @Size(max = 100)
        String name,

        Long classId) {
}
