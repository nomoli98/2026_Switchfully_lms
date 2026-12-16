package com.application.lms.chat.client;

import com.application.lms.chat.config.ChatProperties;
import com.application.lms.exception.ChatUnavailableException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;

import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.header;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.jsonPath;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.method;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withServerError;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

class ClaudeClientTest {

    private static final String URL = "https://claude.test";
    private static final List<McpToolDefinition> TOOLS =
            List.of(new McpToolDefinition("get_class", "Returns a class.", Map.of("type", "object"), true, false));
    private static final List<Map<String, Object>> MESSAGES = List.of(Map.of("role", "user", "content", "Hi"));

    private MockRestServiceServer server;
    private ClaudeClient client;

    @BeforeEach
    void setUp() {
        createClient("test-key");
    }

    @Test
    void createMessage_sendsTheRequestAndReadsTheAnswer() {
        server.expect(requestTo(URL + "/v1/messages"))
              .andExpect(method(HttpMethod.POST))
              .andExpect(header("x-api-key", "test-key"))
              .andExpect(header("anthropic-version", ClaudeClient.API_VERSION))
              .andExpect(jsonPath("$.model").value("test-model"))
              .andExpect(jsonPath("$.system[0].text").value("system"))
              .andExpect(jsonPath("$.tools[0].name").value("get_class"))
              .andExpect(jsonPath("$.tools[0].input_schema.type").value("object"))
              .andExpect(jsonPath("$.messages[0].content").value("Hi"))
              .andRespond(withSuccess("""
                      {"stop_reason": "tool_use", "content": [
                        {"type": "text", "text": "Let me look."},
                        {"type": "tool_use", "id": "t1", "name": "get_class", "input": {"classId": 4}}]}
                      """, MediaType.APPLICATION_JSON));

        ClaudeResponse response = client.createMessage("system", TOOLS, MESSAGES);

        assertThat(response.stopReason()).isEqualTo("tool_use");
        assertThat(response.text()).isEqualTo("Let me look.");
        assertThat(response.toolUses()).hasSize(1);
        assertThat(response.toolUses().get(0).input()).containsEntry("classId", 4);
        server.verify();
    }

    @Test
    void createMessage_claudeFails_throwsChatUnavailableWithoutTheKey() {
        server.expect(requestTo(URL + "/v1/messages")).andRespond(withServerError());

        assertThatThrownBy(() -> client.createMessage("system", TOOLS, MESSAGES))
                .isInstanceOf(ChatUnavailableException.class)
                .hasMessageNotContaining("test-key");
    }

    @Test
    void createMessage_withoutKey_throwsChatUnavailableAndCallsNothing() {
        createClient("");

        assertThatThrownBy(() -> client.createMessage("system", TOOLS, MESSAGES))
                .isInstanceOf(ChatUnavailableException.class);
        server.verify();
    }

    @Test
    void createMessage_answerWithoutContent_throwsChatUnavailable() {
        server.expect(requestTo(URL + "/v1/messages")).andRespond(withSuccess("{}", MediaType.APPLICATION_JSON));

        assertThatThrownBy(() -> client.createMessage("system", TOOLS, MESSAGES))
                .isInstanceOf(ChatUnavailableException.class);
    }

    @Test
    void properties_toString_hidesTheKey() {
        assertThat(new ChatProperties("test-key", "m", URL, "u").toString()).doesNotContain("test-key");
    }

    private void createClient(String apiKey) {
        RestClient.Builder builder = RestClient.builder();
        server = MockRestServiceServer.bindTo(builder).build();
        client = new ClaudeClient(new ChatProperties(apiKey, "test-model", URL, "unused"), builder);
    }
}
