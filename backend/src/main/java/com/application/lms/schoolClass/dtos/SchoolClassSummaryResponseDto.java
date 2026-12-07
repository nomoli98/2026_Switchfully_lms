package com.application.lms.schoolClass.dtos;

import com.application.lms.schoolClass.domain.Status;

import java.time.LocalDate;

public record SchoolClassSummaryResponseDto(Long id,
                                            String name,
                                            LocalDate startDate,
                                            LocalDate endDate,
                                            Long studentCount,
                                            Integer courseCount,
                                            Integer coachCount,
                                            Status status) {
}
