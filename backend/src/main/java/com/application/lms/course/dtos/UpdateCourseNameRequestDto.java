package com.application.lms.course.dtos;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record UpdateCourseNameRequestDto(
        @NotBlank
        @Size(max = 100) String name
) {
}
