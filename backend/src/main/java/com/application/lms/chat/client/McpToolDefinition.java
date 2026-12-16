package com.application.lms.chat.client;

import java.util.Map;

public record McpToolDefinition(String name,
                                String description,
                                Map<String, Object> inputSchema,
                                boolean readOnly,
                                boolean destructive) {
}
