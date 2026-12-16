package com.application.lms.chat.controller;

import com.application.lms.chat.client.ClaudeClient;
import com.application.lms.chat.client.ClaudeResponse;
import com.application.lms.chat.client.McpClient;
import com.application.lms.chat.client.McpToolDefinition;
import com.application.lms.exception.ChatUnavailableException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.RequestPostProcessor;

import java.util.List;
import java.util.Map;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
class ChatControllerIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private ClaudeClient claudeClient;

    @MockitoBean
    private McpClient mcpClient;

    @BeforeEach
    void setUp() {
        when(mcpClient.listTools(any())).thenReturn(List.of(
                new McpToolDefinition("create_course", "Coach only.", Map.of("type", "object"), false, false)));
    }

    @Test
    void sendMessage_asCoach_returnsTheReply() throws Exception {
        when(claudeClient.createMessage(any(), any(), any())).thenReturn(
                new ClaudeResponse("end_turn", List.of(Map.of("type", "text", "text", "Hello!"))));

        send("{\"message\": \"Hi\"}", tokenOf("coach"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.conversationId").isNotEmpty())
                .andExpect(jsonPath("$.reply").value("Hello!"));
    }

    @Test
    void sendMessage_change_returnsTheConfirmation() throws Exception {
        when(claudeClient.createMessage(any(), any(), any())).thenReturn(
                new ClaudeResponse("tool_use", List.of(Map.of("type", "tool_use", "id", "t1", "name", "create_course",
                                                              "input", Map.of("name", "Java")))));

        send("{\"message\": \"Create Java\"}", tokenOf("coach"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.confirmation.id").isNotEmpty())
                .andExpect(jsonPath("$.confirmation.actions[0].title").value("Create course"))
                .andExpect(jsonPath("$.confirmation.actions[0].details[0].label").value("Name"))
                .andExpect(jsonPath("$.confirmation.actions[0].details[0].value").value("Java"));
    }

    @Test
    void sendMessage_withoutToken_returns401() throws Exception {
        mockMvc.perform(post("/chat/messages").contentType(MediaType.APPLICATION_JSON).content("{\"message\": \"Hi\"}"))
               .andExpect(status().isUnauthorized());
    }

    @Test
    void sendMessage_withoutRole_returns403() throws Exception {
        send("{\"message\": \"Hi\"}", tokenOf("other")).andExpect(status().isForbidden());
    }

    @Test
    void sendMessage_blank_returns400() throws Exception {
        send("{\"message\": \" \"}", tokenOf("student")).andExpect(status().isBadRequest());
    }

    @Test
    void sendMessage_claudeUnavailable_returns503() throws Exception {
        when(claudeClient.createMessage(any(), any(), any())).thenThrow(new ChatUnavailableException("down"));

        send("{\"message\": \"Hi\"}", tokenOf("student")).andExpect(status().isServiceUnavailable());
    }

    @Test
    void confirm_unknownConversation_returns404() throws Exception {
        mockMvc.perform(post("/chat/confirmations").with(tokenOf("coach"))
                                                   .contentType(MediaType.APPLICATION_JSON)
                                                   .content("""
                                                            {"conversationId": "x", "confirmationId": "y", "approved": true}
                                                            """))
               .andExpect(status().isNotFound());
    }

    private ResultActions send(String body, RequestPostProcessor token) throws Exception {
        return mockMvc.perform(post("/chat/messages").with(token)
                                                     .contentType(MediaType.APPLICATION_JSON)
                                                     .content(body));
    }

    private static RequestPostProcessor tokenOf(String role) {
        return jwt().jwt(token -> token.subject("kc-" + role)).authorities(new SimpleGrantedAuthority(role));
    }
}
