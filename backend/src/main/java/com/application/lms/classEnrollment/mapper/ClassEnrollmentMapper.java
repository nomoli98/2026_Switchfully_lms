package com.application.lms.classEnrollment.mapper;

import com.application.lms.classEnrollment.domain.ClassEnrollment;
import com.application.lms.classEnrollment.dtos.ClassEnrollmentResponseDto;
import org.springframework.stereotype.Component;

@Component
public class ClassEnrollmentMapper {

    public ClassEnrollmentResponseDto toDto(ClassEnrollment classEnrollment) {
        return new ClassEnrollmentResponseDto(classEnrollment.getId(),
                                              classEnrollment.getStudent().getId(),
                                              classEnrollment.getSchoolClass().getId(),
                                              classEnrollment.getJoinedAt(),
                                              classEnrollment.getLeftAt());
    }
}
