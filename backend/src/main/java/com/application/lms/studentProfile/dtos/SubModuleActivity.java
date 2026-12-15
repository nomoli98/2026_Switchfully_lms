package com.application.lms.studentProfile.dtos;

import java.time.LocalDateTime;

public record SubModuleActivity(Long subModuleId, LocalDateTime lastActivityAt) {}
