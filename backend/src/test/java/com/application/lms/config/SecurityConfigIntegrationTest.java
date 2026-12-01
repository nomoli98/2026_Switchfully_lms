package com.application.lms.config;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.authentication.AbstractAuthenticationToken;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationConverter;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.options;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@Import(SecurityConfigIntegrationTest.TestController.class)
class SecurityConfigIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private JwtAuthenticationConverter jwtAuthenticationConverter;

    @Test
    void request_withoutToken_returns401() throws Exception {
        mockMvc.perform(get("/test/authenticated"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void request_withToken_returns200() throws Exception {
        mockMvc.perform(get("/test/authenticated").with(jwt()))
                .andExpect(status().isOk());
    }

    @Test
    void coachEndpoint_asStudent_returns403() throws Exception {
        mockMvc.perform(get("/test/coach-only")
                        .with(jwt().authorities(new SimpleGrantedAuthority("student"))))
                .andExpect(status().isForbidden());
    }

    @Test
    void coachEndpoint_asCoach_returns200() throws Exception {
        mockMvc.perform(get("/test/coach-only")
                        .with(jwt().authorities(new SimpleGrantedAuthority("coach"))))
                .andExpect(status().isOk());
    }

    @Test
    void swaggerDocs_withoutToken_returns200() throws Exception {
        mockMvc.perform(get("/v3/api-docs"))
                .andExpect(status().isOk());
    }

    @Test
    void apiDocs_declareBearerSecurityScheme() throws Exception {
        mockMvc.perform(get("/v3/api-docs"))
                .andExpect(jsonPath("$.components.securitySchemes['bearer-jwt'].scheme").value("bearer"));
    }

    @Test
    void preflightRequest_fromAngular_isAllowed() throws Exception {
        mockMvc.perform(options("/test/authenticated")
                        .header("Origin", "http://localhost:4200")
                        .header("Access-Control-Request-Method", "GET"))
                .andExpect(status().isOk())
                .andExpect(header().string("Access-Control-Allow-Origin", "http://localhost:4200"));
    }

    @Test
    void jwtConverter_readsKeycloakRealmRoles() {
        Jwt token = Jwt.withTokenValue("token")
                .header("alg", "none")
                .subject("keycloak-id")
                .claim("realm_access", Map.of("roles", List.of("coach")))
                .build();

        AbstractAuthenticationToken authentication = jwtAuthenticationConverter.convert(token);

        assertThat(authentication.getAuthorities())
                .extracting(GrantedAuthority::getAuthority)
                .contains("coach");
    }

    @RestController
    static class TestController {

        @GetMapping("/test/authenticated")
        String authenticated() {
            return "ok";
        }

        @GetMapping("/test/coach-only")
        @PreAuthorize("hasAuthority('coach')")
        String coachOnly() {
            return "ok";
        }
    }
}