package com.application.lms.studentProfile.dtos;

import com.application.lms.codelabProgress.dtos.ModuleProgressDto;
import com.application.lms.codelabProgress.dtos.SubModuleProgressDto;

import java.time.LocalDate;
import java.util.List;

/** running is false before the start date: the student cannot change their statuses yet. */
public record CurrentClassProgressDto(Long classId, String className,
                                      LocalDate startDate, LocalDate endDate, boolean running,
                                      long done, long total, int percentage,
                                      List<ProfileCourseDto> courses,
                                      List<ModuleProgressDto> modules,
                                      List<SubModuleProgressDto> subModules) {}
