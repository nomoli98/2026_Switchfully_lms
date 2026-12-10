package com.application.lms.subModule.dtos;

public record SubModuleListingResponseDto(
        Long id,
        String name,
        Long codelabCount
) {
}