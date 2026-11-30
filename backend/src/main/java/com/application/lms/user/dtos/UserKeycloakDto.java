package com.application.lms.user.dtos;

import org.springframework.security.oauth2.jwt.Jwt;

public record UserKeycloakDto(String keycloakId, String email, String displayName) {

    public static UserKeycloakDto from(Jwt jwt) {
        return new UserKeycloakDto(
                jwt.getSubject(),
                jwt.getClaimAsString("email"),
                jwt.getClaimAsString("display_name"));
    }
}
