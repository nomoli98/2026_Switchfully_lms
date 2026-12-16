package com.application.lms.chat.client;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.web.client.RestClient;

import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;

/** Calls the real /mcp over HTTP. Only reads and refused changes: there is no rollback here. */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class McpClientIntegrationTest {

    @Value("${local.server.port}")
    private int port;

    @MockitoBean
    private JwtDecoder jwtDecoder;

    private McpClient client;

    @BeforeEach
    void setUp() {
        client = new McpClient("http://localhost:" + port + "/mcp", RestClient.builder());
        when(jwtDecoder.decode("coach-token")).thenReturn(token("coach-token", "kc-coach", "coach"));
        when(jwtDecoder.decode("student-token")).thenReturn(token("student-token", "kc-student", "student"));
    }

    @Test
    void listTools_everyToolSaysWhoMayUseIt() {
        List<McpToolDefinition> tools = client.listTools("coach-token");

        // ChatService chooses the tools of a user with this first sentence.
        assertThat(tools).isNotEmpty().allSatisfy(tool ->
                assertThat(tool.description()).matches("(?s)(Coach only|Student only|Students and coaches).*"));
    }

    @Test
    void listTools_readsTheReadOnlyHint() {
        List<McpToolDefinition> tools = client.listTools("coach-token");

        assertThat(tools).filteredOn(McpToolDefinition::readOnly).extracting(McpToolDefinition::name)
                         .contains("list_courses").doesNotContain("create_course", "remove_course_from_class");
    }

    @Test
    void callTool_usesTheRightsOfTheToken() {
        assertThat(client.callTool("list_courses", Map.of(), "coach-token").isError()).isFalse();
        assertThat(client.callTool("create_course", Map.of("name", "Hacked"), "student-token").isError()).isTrue();
    }

    private static Jwt token(String value, String subject, String role) {
        return Jwt.withTokenValue(value)
                  .header("alg", "none")
                  .subject(subject)
                  .claim("realm_access", Map.of("roles", List.of(role)))
                  .build();
    }
}
