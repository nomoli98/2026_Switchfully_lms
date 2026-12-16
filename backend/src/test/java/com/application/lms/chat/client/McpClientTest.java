package com.application.lms.chat.client;

import com.application.lms.exception.ChatUnavailableException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;

import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.header;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.jsonPath;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withServerError;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

class McpClientTest {

    private static final String URL = "http://localhost:8080/mcp";

    private MockRestServiceServer server;
    private McpClient client;

    @BeforeEach
    void setUp() {
        RestClient.Builder builder = RestClient.builder();
        server = MockRestServiceServer.bindTo(builder).build();
        client = new McpClient(URL, builder);
    }

    @Test
    void listTools_sendsTheTokenAndReadsTheHints() {
        server.expect(requestTo(URL))
              .andExpect(header(HttpHeaders.AUTHORIZATION, "Bearer user-token"))
              .andExpect(jsonPath("$.method").value("tools/list"))
              .andRespond(withSuccess("""
                      {"jsonrpc": "2.0", "id": 1, "result": {"tools": [
                        {"name": "read", "description": "R", "inputSchema": {"type": "object"},
                         "annotations": {"readOnlyHint": true, "destructiveHint": false}},
                        {"name": "unknown", "description": "U", "inputSchema": {"type": "object"}}]}}
                      """, MediaType.APPLICATION_JSON));

        List<McpToolDefinition> tools = client.listTools("user-token");

        assertThat(tools).containsExactly(
                new McpToolDefinition("read", "R", Map.of("type", "object"), true, false),
                new McpToolDefinition("unknown", "U", Map.of("type", "object"), false, true));
        server.verify();
    }

    @Test
    void listTools_severalPages_readsThemAll() {
        server.expect(requestTo(URL)).andRespond(withSuccess("""
                {"result": {"tools": [{"name": "a", "description": "A"}], "nextCursor": "page-2"}}
                """, MediaType.APPLICATION_JSON));
        server.expect(requestTo(URL))
              .andExpect(jsonPath("$.params.cursor").value("page-2"))
              .andRespond(withSuccess("""
                      {"result": {"tools": [{"name": "b", "description": "B"}]}}
                      """, MediaType.APPLICATION_JSON));

        assertThat(client.listTools("user-token")).extracting(McpToolDefinition::name).containsExactly("a", "b");
    }

    @Test
    void listTools_serverFails_throwsChatUnavailable() {
        server.expect(requestTo(URL)).andRespond(withServerError());

        assertThatThrownBy(() -> client.listTools("user-token")).isInstanceOf(ChatUnavailableException.class);
    }

    @Test
    void callTool_returnsTheText() {
        server.expect(requestTo(URL))
              .andExpect(jsonPath("$.method").value("tools/call"))
              .andExpect(jsonPath("$.params.name").value("get_course"))
              .andExpect(jsonPath("$.params.arguments.courseId").value(3))
              .andRespond(withSuccess("""
                      {"result": {"content": [{"type": "text", "text": "Java"}], "isError": false}}
                      """, MediaType.APPLICATION_JSON));

        assertThat(client.callTool("get_course", Map.of("courseId", 3), "user-token"))
                .isEqualTo(new McpToolResult("Java", false));
    }

    @Test
    void callTool_toolError_isReturnedAsAnError() {
        server.expect(requestTo(URL)).andRespond(withSuccess("""
                {"result": {"content": [{"type": "text", "text": "Access Denied"}], "isError": true}}
                """, MediaType.APPLICATION_JSON));

        assertThat(client.callTool("rename_course", Map.of(), "user-token"))
                .isEqualTo(new McpToolResult("Access Denied", true));
    }

    @Test
    void callTool_jsonRpcError_isReturnedAsAnError() {
        server.expect(requestTo(URL)).andRespond(withSuccess("""
                {"error": {"code": -32602, "message": "Unknown tool"}}
                """, MediaType.APPLICATION_JSON));

        assertThat(client.callTool("nope", Map.of(), "user-token")).isEqualTo(new McpToolResult("Unknown tool", true));
    }

    @Test
    void callTool_serverFails_isReturnedAsAnError() {
        server.expect(requestTo(URL)).andRespond(withServerError());

        assertThat(client.callTool("get_course", Map.of(), "user-token"))
                .isEqualTo(new McpToolResult(McpClient.NO_ANSWER_MESSAGE, true));
    }
}
