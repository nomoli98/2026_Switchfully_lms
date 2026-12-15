package com.application.lms.studentProfile.dtos;

import java.time.LocalDateTime;

public record ProfileCourseDto(Long id, String name, long moduleCount,
                               long done, long total, int percentage,
                               ProgressState state, LocalDateTime lastActivityAt) {}
