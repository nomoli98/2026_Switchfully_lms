package com.application.lms.schoolClass.mappers;

import com.application.lms.schoolClass.domain.SchoolClass;
import com.application.lms.schoolClass.dtos.SchoolClassSummaryResponseDto;
import org.springframework.stereotype.Component;

@Component
public class SchoolClassMapper {

    public SchoolClassSummaryResponseDto toDto(SchoolClass schoolClass, Long studentCount, Integer courseCount, Integer coachCount, boolean active) {
        return new SchoolClassSummaryResponseDto(schoolClass.getId(), schoolClass.getName(), schoolClass.getStartDate(), schoolClass.getEndDate(),
                studentCount, courseCount, coachCount, active);
    }
}
