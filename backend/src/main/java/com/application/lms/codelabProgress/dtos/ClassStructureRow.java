package com.application.lms.codelabProgress.dtos;

public record ClassStructureRow(Long courseId, String courseName,
                                Long moduleId, String moduleName,
                                Long subModuleId, String subModuleName) {}
