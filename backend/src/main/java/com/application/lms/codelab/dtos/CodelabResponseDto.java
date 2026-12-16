package com.application.lms.codelab.dtos;

public record CodelabResponseDto(Long id,
                                 String name,
                                 Long position,
                                 Long subModuleId) {
}
