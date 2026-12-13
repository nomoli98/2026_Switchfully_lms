package com.application.lms.keycloak;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class KeycloakAdminPropertiesTest {

    @Test
    void toString_neverShowsTheClientSecret() {
        KeycloakAdminProperties properties = new KeycloakAdminProperties(
                "http://localhost:8180", "lms", "backend-service", "super-secret-value", "");

        assertThat(properties.toString())
                .doesNotContain("super-secret-value")
                .contains("backend-service");
    }
}