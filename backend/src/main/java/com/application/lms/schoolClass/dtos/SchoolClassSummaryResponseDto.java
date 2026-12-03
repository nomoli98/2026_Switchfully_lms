package com.application.lms.schoolClass.dtos;

import java.time.LocalDate;

public record SchoolClassSummaryResponseDto(Long id, String name, LocalDate startDate, LocalDate endDate,
Long studentCount, Integer courseCount, Integer coachCount, boolean active) {
}
