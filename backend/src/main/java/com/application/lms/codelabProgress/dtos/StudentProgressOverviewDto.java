package com.application.lms.codelabProgress.dtos;

import java.util.List;

public record StudentProgressOverviewDto(Long studentId, Long classId,
                                         long done, long total, int percentage,
                                         List<CourseProgressDto> courses,
                                         List<ModuleProgressDto> modules,
                                         List<SubModuleProgressDto> subModules) {}
