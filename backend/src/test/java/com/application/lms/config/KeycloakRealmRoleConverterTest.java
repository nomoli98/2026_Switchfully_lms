package com.application.lms.config;

import org.junit.jupiter.api.Test;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.oauth2.jwt.Jwt;

import java.util.Collection;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

class KeycloakRealmRoleConverterTest {

    private final KeycloakRealmRoleConverter converter = new KeycloakRealmRoleConverter();

    @Test
    void convert_givenRealmRoles_returnsOneAuthorityPerRole() {
        Jwt jwt = Jwt.withTokenValue("token")
                .header("alg", "none")
                .claim("realm_access", Map.of("roles", List.of("coach", "student")))
                .build();

        Collection<GrantedAuthority> authorities = converter.convert(jwt);

        assertThat(authorities)
                .extracting(GrantedAuthority::getAuthority)
                .containsExactlyInAnyOrder("coach", "student");
    }

    @Test
    void convert_withoutRealmAccess_returnsNoAuthority() {
        Jwt jwt = Jwt.withTokenValue("token")
                .header("alg", "none")
                .subject("some-user")
                .build();

        assertThat(converter.convert(jwt)).isEmpty();
    }
}