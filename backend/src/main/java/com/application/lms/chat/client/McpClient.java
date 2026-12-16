package com.application.lms.chat.client;

import com.application.lms.chat.config.ChatProperties;
import com.application.lms.exception.ChatUnavailableException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.MediaType;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

import java.time.Duration;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * Calls our own /mcp endpoint with the token of the logged-in user.
 * The server is STATELESS (see application.properties): one POST per call, no session to open first.
 */
@Component
public class McpClient {

    static final String NO_ANSWER_MESSAGE =
            "The LMS did not answer. If this was a change, it may or may not have been made: check before trying again.";
    private static final ParameterizedTypeReference<Map<String, Object>> JSON_OBJECT = new ParameterizedTypeReference<>() {
    };
    private static final Logger logger = LoggerFactory.getLogger(McpClient.class);

    private final RestClient restClient;

    @Autowired
    public McpClient(ChatProperties properties) {
        this(properties.mcpUrl(), RestClient.builder().requestFactory(requestFactory()));
    }

    McpClient(String mcpUrl, RestClient.Builder restClientBuilder) {
        this.restClient = restClientBuilder.baseUrl(mcpUrl).build();
    }

    public List<McpToolDefinition> listTools(String token) {
        List<McpToolDefinition> tools = new ArrayList<>();
        Map<String, Object> params = Map.of();
        try {
            while (true) {
                Map<String, Object> result = asMap(post("tools/list", params, token).get("result"));
                asList(result.get("tools")).forEach(tool -> tools.add(toDefinition(asMap(tool))));
                if (!(result.get("nextCursor") instanceof String cursor) || cursor.isBlank()) {
                    break;
                }
                params = Map.of("cursor", cursor);
            }
        } catch (RestClientException exception) {
            throw new ChatUnavailableException("Could not list the MCP tools: " + exception.getMessage(), exception);
        }
        if (tools.isEmpty()) {
            throw new ChatUnavailableException("The MCP server returned no tools");
        }
        return tools;
    }

    /** Never throws for a failed call: Claude gets the error as a result and explains it to the user. */
    public McpToolResult callTool(String name, Map<String, Object> arguments, String token) {
        Map<String, Object> response;
        try {
            response = post("tools/call", Map.of("name", name, "arguments", arguments), token);
        } catch (RestClientException exception) {
            logger.error("MCP tool {} failed: {}", name, exception.getMessage());
            return new McpToolResult(NO_ANSWER_MESSAGE, true);
        }
        if (response.containsKey("error")) {
            return new McpToolResult(String.valueOf(asMap(response.get("error")).get("message")), true);
        }
        Map<String, Object> result = asMap(response.get("result"));
        String text = asList(result.get("content")).stream()
                                                   .map(McpClient::asMap)
                                                   .filter(block -> "text".equals(block.get("type")))
                                                   .map(block -> String.valueOf(block.get("text")))
                                                   .collect(Collectors.joining("\n"));
        return new McpToolResult(text, Boolean.TRUE.equals(result.get("isError")));
    }

    private Map<String, Object> post(String method, Map<String, Object> params, String token) {
        Map<String, Object> body = new HashMap<>();
        body.put("jsonrpc", "2.0");
        body.put("id", 1);
        body.put("method", method);
        body.put("params", params);
        Map<String, Object> response = restClient.post()
                                                 .headers(headers -> headers.setBearerAuth(token))
                                                 .contentType(MediaType.APPLICATION_JSON)
                                                 .accept(MediaType.APPLICATION_JSON, MediaType.TEXT_EVENT_STREAM)
                                                 .body(body)
                                                 .retrieve()
                                                 .body(JSON_OBJECT);
        return response == null ? Map.of() : response;
    }

    private static McpToolDefinition toDefinition(Map<String, Object> tool) {
        Map<String, Object> annotations = asMap(tool.get("annotations"));
        // Without a hint we take the safe side: the tool changes data and needs a confirmation.
        return new McpToolDefinition((String) tool.get("name"),
                                     String.valueOf(tool.get("description")),
                                     asMap(tool.get("inputSchema")),
                                     Boolean.TRUE.equals(annotations.get("readOnlyHint")),
                                     !Boolean.FALSE.equals(annotations.get("destructiveHint")));
    }

    private static JdkClientHttpRequestFactory requestFactory() {
        JdkClientHttpRequestFactory factory = new JdkClientHttpRequestFactory();
        factory.setReadTimeout(Duration.ofSeconds(20));
        return factory;
    }

    @SuppressWarnings("unchecked")
    private static Map<String, Object> asMap(Object value) {
        return value instanceof Map<?, ?> map ? (Map<String, Object>) map : Map.of();
    }

    private static List<?> asList(Object value) {
        return value instanceof List<?> list ? list : List.of();
    }
}
