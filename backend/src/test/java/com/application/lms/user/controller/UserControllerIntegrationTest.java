package com.application.lms.user.controller;

import com.application.lms.user.repository.UserRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.RequestPostProcessor;
import org.springframework.transaction.annotation.Transactional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class UserControllerIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private UserRepository userRepository;

    @Test
    void getCurrentUser_firstCall_createsUserFromToken() throws Exception {
        mockMvc.perform(get("/users/me").with(annasToken()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").isNumber())
                .andExpect(jsonPath("$.email").value("anna@example.com"))
                .andExpect(jsonPath("$.displayName").value("Anna"));

        assertThat(userRepository.findByKeycloakId("kc-anna")).isPresent();
    }

    @Test
    void getCurrentUser_secondCall_doesNotCreateDuplicate() throws Exception {
        mockMvc.perform(get("/users/me").with(annasToken())).andExpect(status().isOk());
        mockMvc.perform(get("/users/me").with(annasToken())).andExpect(status().isOk());

        assertThat(userRepository.count()).isEqualTo(1);
    }

    @Test
    void getCurrentUser_withoutToken_returns401() throws Exception {
        mockMvc.perform(get("/users/me"))
                .andExpect(status().isUnauthorized());
    }

    private RequestPostProcessor annasToken() {
        return jwt()
                .jwt(token -> token
                        .subject("kc-anna")
                        .claim("email", "anna@example.com")
                        .claim("display_name", "Anna"))
                .authorities(new SimpleGrantedAuthority("student"));
    }

    @Test
    void updateDisplayName_changesTheStoredName() throws Exception {
        mockMvc.perform(get("/users/me").with(annasToken())).andExpect(status().isOk());

        mockMvc.perform(patch("/users/me").with(annasToken())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"displayName\": \"Anna B\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.displayName").value("Anna B"));

        assertThat(userRepository.findByKeycloakId("kc-anna").orElseThrow().getDisplayName()).isEqualTo("Anna B");
    }

    @Test
    void updateDisplayName_withBlankName_returns400() throws Exception {
        mockMvc.perform(patch("/users/me").with(annasToken())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"displayName\": \"\"}"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void updateDisplayName_withoutToken_returns401() throws Exception {
        mockMvc.perform(patch("/users/me")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"displayName\": \"Anna B\"}"))
                .andExpect(status().isUnauthorized());
    }
}