package com.application.lms.codelabProgress.dtos;

import java.util.List;

public record CourseProgressDto(Long id, String name, long done, long total, int percentage,
                                List<ModuleProgressDto> modules) {}
