package com.application.lms.codelabProgress.dtos;

public record CourseProgressDto(Long id, String name,
                                long done, long total, int percentage) {}
