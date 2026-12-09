package com.application.lms.classEnrollment.dtos;

import java.time.LocalDate;

public record ClassEnrollmentResponseDto(Long id, Long studentId, Long classId, LocalDate joinedAt, LocalDate leftAt) {
}
