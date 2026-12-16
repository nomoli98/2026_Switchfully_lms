package com.application.lms.chat.config;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;

@ConfigurationProperties(prefix = "chat")
public record ChatProperties(@DefaultValue("") String apiKey,
                             @DefaultValue("claude-haiku-5-5") String model,
                             @DefaultValue("https://api.anthropic.com") String claudeUrl,
                             @DefaultValue("http://localhost:8080/mcp") String mcpUrl) {
    /** A record prints every field by default: the key must never reach a log. */
    @Override
    public String toString() {
        return "ChatProperties[apiKey=****, model=" + model + ", claudeUrl=" + claudeUrl + ", mcpUrl=" + mcpUrl + "]";
    }
}
