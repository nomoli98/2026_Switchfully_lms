package com.application.lms.schoolClass.mappers;

import com.application.lms.course.domain.Course;
import com.application.lms.course.dtos.CourseResponseDto;
import com.application.lms.schoolClass.domain.SchoolClass;
import com.application.lms.schoolClass.domain.Status;
import com.application.lms.schoolClass.dtos.SchoolClassRequestDto;
import com.application.lms.schoolClass.dtos.SchoolClassResponseDto;
import com.application.lms.schoolClass.dtos.SchoolClassSummaryResponseDto;
import com.application.lms.user.domain.User;
import com.application.lms.user.dtos.UserResponseDto;
import org.springframework.stereotype.Component;

import java.util.HashSet;
import java.util.Set;
import java.util.stream.Collectors;

@Component
public class SchoolClassMapper {

    public SchoolClassResponseDto toDto(SchoolClass entity) {
        Set<UserResponseDto> coaches = entity.getCoaches().stream()
                                             .map(c -> new UserResponseDto(c.getId(),
                                                                           c.getEmail(),
                                                                           c.getDisplayName()))
                                             .collect(Collectors.toSet());
        Set<CourseResponseDto> courses = entity.getClassCourses().stream()
                                               .map(c -> new CourseResponseDto(c.getId(),
                                                                               c.getName()))
                                               .collect(Collectors.toSet());
        return new SchoolClassResponseDto(
                entity.getId(), entity.getName(),
                entity.getStartDate(), entity.getEndDate(),
                coaches, courses);
    }

    public SchoolClassSummaryResponseDto toSummaryDto(SchoolClass schoolClass,
                                                      Long studentCount,
                                                      Integer courseCount,
                                                      Integer coachCount,
                                                      Status status) {
        return new SchoolClassSummaryResponseDto(schoolClass.getId(),
                                                 schoolClass.getName(),
                                                 schoolClass.getStartDate(),
                                                 schoolClass.getEndDate(),
                                                 studentCount,
                                                 courseCount,
                                                 coachCount,
                                                 status);
    }

    public SchoolClass toDomain(SchoolClassRequestDto requestDto, Set<User> coaches) {
        return new SchoolClass(requestDto.name(),
                               requestDto.startDate(),
                               requestDto.endDate(),
                               coaches,
                               new HashSet<Course>());
    }
}
