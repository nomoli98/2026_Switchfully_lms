package com.application.lms.chat.domain;

import java.util.List;
import java.util.Map;

/**
 * Changes waiting for the user's click. Claude expects the results of all its tool calls in one message,
 * so the results of the reads made in the same turn are kept here too.
 */
public record PendingChange(String id, List<ToolUse> changes, List<Map<String, Object>> readResults) {
}
