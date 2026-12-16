package com.application.lms.codelabComment.mcp;

import com.application.lms.codelabComment.dtos.CodelabCommentRequestDto;
import com.application.lms.codelabComment.dtos.CodelabCommentResponseDto;
import com.application.lms.codelabComment.dtos.CommentNotificationResponseDto;
import com.application.lms.codelabComment.service.CodelabCommentService;
import com.application.lms.config.CurrentUser;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDateTime;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class CodelabCommentToolsTest {

    private static final String KEYCLOAK_ID = "kc-user";
    private static final LocalDateTime NOW = LocalDateTime.of(2026, 12, 14, 10, 0);

    @Mock
    private CodelabCommentService codelabCommentService;

    @Mock
    private CurrentUser currentUser;

    @InjectMocks
    private CodelabCommentTools tools;

    @BeforeEach
    void loggedIn() {
        when(currentUser.keycloakId()).thenReturn(KEYCLOAK_ID);
    }

    @Test
    void getMyCodelabComments_usesLoggedInStudent() {
        List<CodelabCommentResponseDto> thread = List.of(comment("Hello"));
        when(codelabCommentService.getMyComments(KEYCLOAK_ID, 7L)).thenReturn(thread);

        assertThat(tools.getMyCodelabComments(7L)).isEqualTo(thread);
    }

    @Test
    void addMyCodelabComment_buildsRequestDto() {
        CodelabCommentResponseDto saved = comment("I am stuck");
        when(codelabCommentService.addStudentComment(KEYCLOAK_ID, 7L, new CodelabCommentRequestDto("I am stuck")))
                .thenReturn(saved);

        assertThat(tools.addMyCodelabComment(7L, "I am stuck")).isEqualTo(saved);
    }

    @Test
    void listMyUnreadComments_usesStudentMethod() {
        List<CommentNotificationResponseDto> unread = List.of(notification());
        when(codelabCommentService.getUnreadNotificationsForStudent(KEYCLOAK_ID)).thenReturn(unread);

        assertThat(tools.listMyUnreadComments()).isEqualTo(unread);
    }

    @Test
    void getCodelabCommentsForCoach_usesLoggedInCoach() {
        List<CodelabCommentResponseDto> comments = List.of(comment("Hello"));
        when(codelabCommentService.getCommentsForCoach(KEYCLOAK_ID, 7L)).thenReturn(comments);

        assertThat(tools.getCodelabCommentsForCoach(7L)).isEqualTo(comments);
    }

    @Test
    void replyToStudentComment_buildsRequestDto() {
        CodelabCommentResponseDto saved = comment("Look at step 2");
        when(codelabCommentService.addCoachReply(KEYCLOAK_ID, 7L, 3L, new CodelabCommentRequestDto("Look at step 2")))
                .thenReturn(saved);

        assertThat(tools.replyToStudentComment(7L, 3L, "Look at step 2")).isEqualTo(saved);
    }

    @Test
    void listUnreadStudentComments_usesCoachMethod() {
        List<CommentNotificationResponseDto> unread = List.of(notification());
        when(codelabCommentService.getUnreadNotificationsForCoach(KEYCLOAK_ID)).thenReturn(unread);

        assertThat(tools.listUnreadStudentComments()).isEqualTo(unread);
    }

    @Test
    void markCommentThreadAsRead_delegatesAndConfirms() {
        String result = tools.markCommentThreadAsRead(7L, 3L);

        verify(codelabCommentService).markThreadAsRead(KEYCLOAK_ID, 7L, 3L);
        assertThat(result).contains("enrollment 3").contains("codelab 7");
    }

    private static CodelabCommentResponseDto comment(String content) {
        return new CodelabCommentResponseDto(1L, 7L, 3L, "Anna", 5L, "Anna", true, content, NOW, null, false);
    }

    private static CommentNotificationResponseDto notification() {
        return new CommentNotificationResponseDto(7L, "Streams", 3L, "Anna", 1, "Anna", "Help", NOW,
                10L, 4L, 20L);
    }
}