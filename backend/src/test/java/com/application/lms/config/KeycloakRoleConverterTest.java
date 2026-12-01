package com.application.lms.config;

import org.junit.jupiter.api.Test;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.oauth2.jwt.Jwt;

import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

class KeycloakRoleConverterTest {

    private final KeycloakRoleConverter converter = new KeycloakRoleConverter("lms-frontend-group1");

    @Test
    void convert_givenRealmRoles_returnsThem() {
        Jwt jwt = token(Map.of("realm_access", Map.of("roles", List.of("coach"))));

        assertThat(converter.convert(jwt))
                .extracting(GrantedAuthority::getAuthority)
                .containsExactly("coach");
    }

    @Test
    void convert_givenRolesOfOurClient_returnsThem() {
        Jwt jwt = token(Map.of("resource_access",
                Map.of("lms-frontend-group1", Map.of("roles", List.of("student")))));

        assertThat(converter.convert(jwt))
                .extracting(GrantedAuthority::getAuthority)
                .containsExactly("student");
    }

    @Test
    void convert_ignoresRolesOfOtherClients() {
        Jwt jwt = token(Map.of("resource_access",
                Map.of("other-group-client", Map.of("roles", List.of("coach")))));

        assertThat(converter.convert(jwt)).isEmpty();
    }

    @Test
    void convert_withoutAnyRole_returnsNoAuthority() {
        Jwt jwt = token(Map.of("sub", "some-user"));

        assertThat(converter.convert(jwt)).isEmpty();
    }

    private Jwt token(Map<String, Object> claims) {
        return Jwt.withTokenValue("token")
                .header("alg", "none")
                .claims(existing -> existing.putAll(claims))
                .build();
    }
}