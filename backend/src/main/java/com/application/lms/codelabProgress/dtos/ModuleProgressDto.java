package com.application.lms.codelabProgress.dtos;

import java.util.List;

public record ModuleProgressDto(Long id, String name, long done, long total, int percentage,
                                List<SubModuleProgressDto> subModules) {}
