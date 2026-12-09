package com.application.lms.codelab.mapper;

import com.application.lms.codelab.domain.Codelab;
import com.application.lms.codelab.dtos.CodelabRequestDto;
import com.application.lms.codelab.dtos.CodelabResponseDto;
import com.application.lms.subModule.domain.SubModule;
import org.springframework.stereotype.Component;

@Component
public class CodelabMapper {

    public CodelabResponseDto toDto(Codelab codelab) {
        return new CodelabResponseDto(
                codelab.getId(),
                codelab.getName(),
                codelab.getPosition()
        );
    }

    public Codelab toDomain(CodelabRequestDto codelabRequestDto, SubModule subModule, Long position) {
        return new Codelab(
                codelabRequestDto.name(),
                subModule,
                position
        );
    }
}
