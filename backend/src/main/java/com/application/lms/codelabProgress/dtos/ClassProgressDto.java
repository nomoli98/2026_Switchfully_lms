package com.application.lms.codelabProgress.dtos;

import java.util.List;

public record ClassProgressDto(Long classId, String className,
                               int averagePercentage, List<StudentProgressDto> students) {}
