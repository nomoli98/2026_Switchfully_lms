package com.application.lms.codelabProgress.dtos;

public record SubModuleProgressDto(Long id, String name, long done, long total, int percentage) {}

