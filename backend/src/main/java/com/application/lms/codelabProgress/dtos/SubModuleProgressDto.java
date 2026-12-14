package com.application.lms.codelabProgress.dtos;

public record SubModuleProgressDto(Long id, String name, Long moduleId,
                                   long done, long total, int percentage) {}
