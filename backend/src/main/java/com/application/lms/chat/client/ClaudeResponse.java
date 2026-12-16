package com.application.lms.chat.client;

import com.application.lms.chat.domain.ToolUse;

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/** content is kept exactly as received: it has to be sent back unchanged in the next call. */
public record ClaudeResponse(String stopReason, List<Map<String, Object>> content) {

    public String text() {
        return content.stream()
                      .filter(block -> "text".equals(block.get("type")))
                      .map(block -> String.valueOf(block.get("text")))
                      .collect(Collectors.joining("\n"))
                      .trim();
    }

    @SuppressWarnings("unchecked")
    public List<ToolUse> toolUses() {
        return content.stream()
                      .filter(block -> "tool_use".equals(block.get("type")))
                      .map(block -> new ToolUse((String) block.get("id"),
                                                (String) block.get("name"),
                                                block.get("input") instanceof Map<?, ?> input
                                                        ? (Map<String, Object>) input : Map.of()))
                      .toList();
    }
}
