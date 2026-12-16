package com.application.lms.codelab.mapper;

import com.application.lms.codelab.domain.Codelab;
import com.application.lms.codelab.dtos.CodelabRequestDto;
import com.application.lms.codelab.dtos.CodelabResponseDto;
import com.application.lms.subModule.domain.SubModule;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
public class CodelabMapper {

    public CodelabResponseDto toDto(Codelab codelab) {
        return new CodelabResponseDto(
                codelab.getId(),
                codelab.getName(),
                codelab.getPosition(),
                codelab.getSubModule() == null ? null : codelab.getSubModule().getId()
        );
    }

    public List<CodelabResponseDto> toDto(List<Codelab> codelabs) {
        return codelabs.stream()
                .map(this::toDto)
                .toList();
    }

    public Codelab toDomain(CodelabRequestDto codelabRequestDto, SubModule subModule, Long position) {
        return new Codelab(
                codelabRequestDto.name(),
                subModule,
                position
        );
    }
}
