package com.application.lms.classEnrollment.dtos;

import jakarta.validation.constraints.NotNull;

public record ClassEnrollmentRequestDto(@NotNull Long classId) {
}
