package com.application.lms.schoolClass.dtos;

import com.application.lms.schoolClass.domain.Status;

import java.time.LocalDate;

public record SchoolClassSummaryResponseDto(Long id,
                                            String name,
                                            LocalDate startDate,
                                            LocalDate endDate,
                                            Long studentCount,
                                            Long courseCount,
                                            Integer coachCount,
                                            Status status) {
}
