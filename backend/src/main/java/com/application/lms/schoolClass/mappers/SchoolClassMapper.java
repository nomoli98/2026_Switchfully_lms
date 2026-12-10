package com.application.lms.schoolClass.mappers;

import com.application.lms.schoolClass.domain.SchoolClass;
import com.application.lms.schoolClass.domain.Status;
import com.application.lms.schoolClass.dtos.SchoolClassOverviewResponseDto;
import com.application.lms.schoolClass.dtos.SchoolClassRequestDto;
import com.application.lms.schoolClass.dtos.SchoolClassResponseDto;
import com.application.lms.schoolClass.dtos.SchoolClassSummaryResponseDto;
import com.application.lms.user.domain.User;
import com.application.lms.user.dtos.UserResponseDto;
import org.springframework.stereotype.Component;

import java.util.Collection;
import java.util.List;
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
        return new SchoolClassResponseDto(
                entity.getId(), entity.getName(),
                entity.getStartDate(), entity.getEndDate(),
                coaches);
    }

    public List<SchoolClassResponseDto> toDto(List<SchoolClass> schoolClasses) {
        return schoolClasses.stream().map(this::toDto).toList();
    }

    public SchoolClassSummaryResponseDto toSummaryDto(SchoolClass schoolClass,
                                                      Long studentCount,
                                                      Long courseCount,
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
                               coaches);
    }

    public SchoolClassOverviewResponseDto toOverviewDto(SchoolClass entity, List<User> students) {
        return new SchoolClassOverviewResponseDto(
                entity.getId(),
                entity.getName(),
                entity.getStartDate(),
                entity.getEndDate(),
                toUserDtos(entity.getCoaches()),
                toUserDtos(students));
    }

    private Set<UserResponseDto> toUserDtos(Collection<User> users) {
        return users.stream()
                    .map(u -> new UserResponseDto(u.getId(), u.getEmail(), u.getDisplayName()))
                    .collect(Collectors.toSet());
    }
}
