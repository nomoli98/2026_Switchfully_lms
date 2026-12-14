package com.application.lms.schoolClassCoach.dtos;

public record AssignableCoachResponseDto(String keycloakId,
                                         String displayName,
                                         String email,
                                         boolean assigned) {
}