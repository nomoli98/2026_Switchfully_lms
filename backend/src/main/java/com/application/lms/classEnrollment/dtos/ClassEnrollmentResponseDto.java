package com.application.lms.classEnrollment.dtos;

import com.application.lms.schoolClass.dtos.SchoolClassResponseDto;

import java.time.LocalDate;

public record ClassEnrollmentResponseDto(Long id,
                                         Long studentId,
                                         SchoolClassResponseDto schoolClass,
                                         LocalDate joinedAt,
                                         LocalDate leftAt) {
}
