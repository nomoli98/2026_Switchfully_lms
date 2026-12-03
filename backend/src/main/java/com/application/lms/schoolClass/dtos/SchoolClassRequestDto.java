package com.application.lms.schoolClass.dtos;

import java.time.LocalDate;

public record SchoolClassRequestDto (
        String name,
        LocalDate startDate,
        LocalDate endDate
) {}
