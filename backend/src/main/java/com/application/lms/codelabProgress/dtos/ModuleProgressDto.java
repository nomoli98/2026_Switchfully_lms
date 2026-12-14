package com.application.lms.codelabProgress.dtos;

public record ModuleProgressDto(Long id, String name, Long courseId,
                                long done, long total, int percentage) {}
