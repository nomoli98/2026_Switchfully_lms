package com.application.lms.chat.domain;

import java.util.Map;

/** A tool call asked by Claude. */
public record ToolUse(String id, String name, Map<String, Object> input) {
}
