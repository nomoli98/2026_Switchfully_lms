package com.application.lms.studentProfile.dtos;

import java.time.LocalDate;

public record PastClassDto(Long classId, String className,
                           LocalDate startDate, LocalDate endDate, int finalAverage) {}
