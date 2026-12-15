package com.application.lms.studentProfile.dtos;

import java.util.List;

/**
 * coach is true when this user is a coach: they have no progress to show.
 * currentClass is null when the student is not in a class, or when their class has ended.
 */
public record StudentProfileDto(Long id, String email, String displayName, boolean coach,
                                CurrentClassProgressDto currentClass,
                                List<PastClassDto> pastClasses) {}
