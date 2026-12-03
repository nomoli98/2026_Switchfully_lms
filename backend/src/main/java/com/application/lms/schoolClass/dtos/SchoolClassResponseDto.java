package com.application.lms.schoolClass.dtos;

import com.application.lms.course.dtos.CourseResponseDto;
import com.application.lms.user.dtos.UserResponseDto;

import java.time.LocalDate;
import java.util.Set;

public record SchoolClassResponseDto(
        Long id,
        String name,
        LocalDate startDate,
        LocalDate endDate,
        Set<UserResponseDto> coaches,
        Set<CourseResponseDto> courses
) {
}
