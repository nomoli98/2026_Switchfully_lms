package com.application.lms.chat.domain;

import com.application.lms.exception.notFound.ConversationNotFoundException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.Instant;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class ConversationStoreTest {

    private static final Instant NOW = Instant.parse("2026-12-16T10:00:00Z");

    private Clock clock;
    private ConversationStore store;

    @BeforeEach
    void setUp() {
        clock = mock(Clock.class);
        when(clock.instant()).thenReturn(NOW);
        store = new ConversationStore(clock);
    }

    @Test
    void get_byTheOwner_returnsTheConversation() {
        Conversation conversation = store.create("kc-a");

        assertThat(store.get(conversation.getId(), "kc-a")).isSameAs(conversation);
    }

    @Test
    void get_bySomebodyElse_isNotFound() {
        Conversation conversation = store.create("kc-a");

        assertThatThrownBy(() -> store.get(conversation.getId(), "kc-b"))
                .isInstanceOf(ConversationNotFoundException.class);
    }

    @Test
    void get_afterTheTimeToLive_isNotFound() {
        Conversation conversation = store.create("kc-a");
        when(clock.instant()).thenReturn(NOW.plus(ConversationStore.TIME_TO_LIVE).plusSeconds(1));

        assertThatThrownBy(() -> store.get(conversation.getId(), "kc-a"))
                .isInstanceOf(ConversationNotFoundException.class);
    }

    @Test
    void create_whenFull_removesTheOldest() {
        Conversation oldest = store.create("kc-a");
        when(clock.instant()).thenReturn(NOW.plusSeconds(1));
        for (int i = 0; i < ConversationStore.MAX_CONVERSATIONS; i++) {
            store.create("kc-a");
        }

        assertThatThrownBy(() -> store.get(oldest.getId(), "kc-a")).isInstanceOf(ConversationNotFoundException.class);
    }
}
