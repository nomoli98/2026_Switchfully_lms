package com.application.lms.schoolClassCourse.dtos;

import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;

import java.util.List;

public record AssignCoursesRequestDto(
        @NotEmpty List<@NotNull Long> courseIds
) {
}
