package com.application.lms.classEnrollment.mapper;

import com.application.lms.classEnrollment.domain.ClassEnrollment;
import com.application.lms.classEnrollment.dtos.ClassEnrollmentResponseDto;
import com.application.lms.schoolClass.mappers.SchoolClassMapper;
import org.springframework.stereotype.Component;

@Component
public class ClassEnrollmentMapper {

    private final SchoolClassMapper schoolClassMapper;

    public ClassEnrollmentMapper(SchoolClassMapper schoolClassMapper) {
        this.schoolClassMapper = schoolClassMapper;
    }

    public ClassEnrollmentResponseDto toDto(ClassEnrollment classEnrollment) {
        return new ClassEnrollmentResponseDto(classEnrollment.getId(),
                                              classEnrollment.getStudent().getId(),
                                              schoolClassMapper.toDto(classEnrollment.getSchoolClass()),
                                              classEnrollment.getJoinedAt(),
                                              classEnrollment.getLeftAt());
    }
}
