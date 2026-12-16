package com.application.lms.chat.client;

import com.application.lms.chat.config.ChatProperties;
import com.application.lms.exception.ChatUnavailableException;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.MediaType;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

import java.time.Duration;
import java.util.List;
import java.util.Map;

/**
 * Calls the Claude Messages API.
 * The API key is never written to a log or an error message.
 */
@Component
public class ClaudeClient {

    static final String API_VERSION = "2023-06-01";
    static final int MAX_TOKENS = 4096;
    private static final ParameterizedTypeReference<Map<String, Object>> JSON_OBJECT = new ParameterizedTypeReference<>() {
    };

    private final ChatProperties properties;
    private final RestClient restClient;

    @Autowired
    public ClaudeClient(ChatProperties properties) {
        this(properties, RestClient.builder().requestFactory(requestFactory()));
    }

    ClaudeClient(ChatProperties properties, RestClient.Builder restClientBuilder) {
        this.properties = properties;
        this.restClient = restClientBuilder.baseUrl(properties.claudeUrl()).build();
    }

    @SuppressWarnings("unchecked")
    public ClaudeResponse createMessage(String system, List<McpToolDefinition> tools, List<Map<String, Object>> messages) {
        if (!StringUtils.hasText(properties.apiKey())) {
            throw new ChatUnavailableException("The Claude API key is not configured (ANTHROPIC_API_KEY)");
        }

        // cache_control: the tools and the system prompt are the same in every call, so Claude may cache them (cheaper).
        Map<String, Object> request = Map.of(
                "model", properties.model(),
                "max_tokens", MAX_TOKENS,
                "system", List.of(Map.of("type", "text", "text", system,
                                         "cache_control", Map.of("type", "ephemeral"))),
                "tools", tools.stream().map(ClaudeClient::toClaudeTool).toList(),
                "messages", messages);

        Map<String, Object> response;
        try {
            response = restClient.post()
                                 .uri("/v1/messages")
                                 .header("x-api-key", properties.apiKey())
                                 .header("anthropic-version", API_VERSION)
                                 .contentType(MediaType.APPLICATION_JSON)
                                 .body(request)
                                 .retrieve()
                                 .body(JSON_OBJECT);
        } catch (RestClientException exception) {
            throw new ChatUnavailableException("The call to Claude failed: " + exception.getMessage(), exception);
        }

        if (response == null || !(response.get("content") instanceof List<?> content)) {
            throw new ChatUnavailableException("Claude answered without content");
        }
        return new ClaudeResponse((String) response.get("stop_reason"), (List<Map<String, Object>>) content);
    }

    private static Map<String, Object> toClaudeTool(McpToolDefinition tool) {
        return Map.of("name", tool.name(),
                      "description", tool.description(),
                      "input_schema", tool.inputSchema());
    }

    private static JdkClientHttpRequestFactory requestFactory() {
        JdkClientHttpRequestFactory factory = new JdkClientHttpRequestFactory();
        factory.setReadTimeout(Duration.ofSeconds(45));
        return factory;
    }
}
