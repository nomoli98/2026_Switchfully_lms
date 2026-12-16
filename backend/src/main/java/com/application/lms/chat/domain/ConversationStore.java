package com.application.lms.chat.domain;

import com.application.lms.exception.notFound.ConversationNotFoundException;
import org.springframework.stereotype.Component;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.Comparator;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Keeps the conversations in memory: they are lost on a restart, and it only works with one backend instance
 * (max-task-count: 1 in deploy-backend.yml).
 */
@Component
public class ConversationStore {

    static final Duration TIME_TO_LIVE = Duration.ofHours(1);
    static final int MAX_CONVERSATIONS = 500;

    private final Map<String, Conversation> conversations = new ConcurrentHashMap<>();
    private final Clock clock;

    public ConversationStore(Clock clock) {
        this.clock = clock;
    }

    public Conversation create(String ownerKeycloakId) {
        removeOldConversations();
        Conversation conversation = new Conversation(UUID.randomUUID().toString(), ownerKeycloakId, clock.instant());
        conversations.put(conversation.getId(), conversation);
        return conversation;
    }

    /** The conversation of somebody else is "not found": we do not tell that it exists. */
    public Conversation get(String id, String ownerKeycloakId) {
        removeOldConversations();
        Conversation conversation = conversations.get(id);
        if (conversation == null || !conversation.getOwnerKeycloakId().equals(ownerKeycloakId)) {
            throw new ConversationNotFoundException();
        }
        conversation.touch(clock.instant());
        return conversation;
    }

    private void removeOldConversations() {
        Instant limit = clock.instant().minus(TIME_TO_LIVE);
        conversations.values().removeIf(conversation -> conversation.getLastUsedAt().isBefore(limit));
        if (conversations.size() >= MAX_CONVERSATIONS) {
            conversations.values().stream()
                         .min(Comparator.comparing(Conversation::getLastUsedAt))
                         .ifPresent(oldest -> conversations.remove(oldest.getId()));
        }
    }
}
