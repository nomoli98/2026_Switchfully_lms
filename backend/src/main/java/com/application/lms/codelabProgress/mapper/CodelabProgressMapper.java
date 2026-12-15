package com.application.lms.codelabProgress.mapper;

import com.application.lms.codelabProgress.domain.CodelabProgress;
import com.application.lms.codelabProgress.dtos.CodelabProgressResponseDto;
import org.springframework.stereotype.Component;

@Component
public class CodelabProgressMapper {
    public CodelabProgressResponseDto toDto(CodelabProgress codelabProgress) {
        return new CodelabProgressResponseDto(
                codelabProgress.getId(),
                codelabProgress.getClassEnrollment().getStudent().getId(),
                codelabProgress.getClassEnrollment().getSchoolClass().getId(),
                codelabProgress.getCodelab().getId(),
                codelabProgress.getStatus().name()
        );
    }
}
