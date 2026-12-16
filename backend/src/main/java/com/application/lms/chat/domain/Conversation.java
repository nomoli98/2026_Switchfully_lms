package com.application.lms.chat.domain;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/** Messages are kept in the format of the Claude API. Use it inside synchronized (conversation). */
public class Conversation {

    private final String id;
    private final String ownerKeycloakId;
    private final List<Map<String, Object>> messages = new ArrayList<>();
    private PendingChange pendingChange;
    private volatile Instant lastUsedAt;

    public Conversation(String id, String ownerKeycloakId, Instant now) {
        this.id = id;
        this.ownerKeycloakId = ownerKeycloakId;
        this.lastUsedAt = now;
    }

    public void addUserMessage(List<Map<String, Object>> content) {
        messages.add(Map.of("role", "user", "content", content));
    }

    public void addAssistantMessage(List<Map<String, Object>> content) {
        messages.add(Map.of("role", "assistant", "content", content));
    }

    public void addAssistantText(String text) {
        addAssistantMessage(List.of(Map.of("type", "text", "text", text)));
    }

    /** Puts back an earlier state, so a failed message can simply be sent again. */
    public void restore(List<Map<String, Object>> earlierMessages, PendingChange earlierPendingChange) {
        messages.clear();
        messages.addAll(earlierMessages);
        pendingChange = earlierPendingChange;
    }

    public List<Map<String, Object>> getMessages() {
        return List.copyOf(messages);
    }

    public PendingChange getPendingChange() {
        return pendingChange;
    }

    public void setPendingChange(PendingChange pendingChange) {
        this.pendingChange = pendingChange;
    }

    public void touch(Instant now) {
        lastUsedAt = now;
    }

    public String getId() {
        return id;
    }

    public String getOwnerKeycloakId() {
        return ownerKeycloakId;
    }

    public Instant getLastUsedAt() {
        return lastUsedAt;
    }
}
