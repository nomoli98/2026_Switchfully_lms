package com.application.lms.chat.service;

import com.application.lms.chat.client.ClaudeClient;
import com.application.lms.chat.client.ClaudeResponse;
import com.application.lms.chat.client.McpClient;
import com.application.lms.chat.client.McpToolDefinition;
import com.application.lms.chat.client.McpToolResult;
import com.application.lms.chat.domain.ChatUser;
import com.application.lms.chat.domain.ConversationStore;
import com.application.lms.chat.domain.ToolUse;
import com.application.lms.chat.dtos.ChatConfirmationRequestDto;
import com.application.lms.chat.dtos.ChatDetailDto;
import com.application.lms.chat.dtos.ChatMessageRequestDto;
import com.application.lms.chat.dtos.ChatResponseDto;
import com.application.lms.exception.ChatUnavailableException;
import com.application.lms.exception.ConflictException;
import com.application.lms.exception.notFound.ConversationNotFoundException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.atLeastOnce;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class ChatServiceTest {

    private static final ChatUser COACH = new ChatUser("kc-coach", "coach-token", Set.of("coach"));
    private static final ChatUser STUDENT = new ChatUser("kc-student", "student-token", Set.of("student"));
    private static final Map<String, Object> RENAME_INPUT = Map.of("courseId", 3, "newName", "Java advanced");

    private ClaudeClient claudeClient;
    private McpClient mcpClient;
    private ChatDetailsMapper detailsMapper;
    private ChatService chatService;

    @BeforeEach
    void setUp() {
        claudeClient = mock(ClaudeClient.class);
        mcpClient = mock(McpClient.class);
        detailsMapper = mock(ChatDetailsMapper.class);
        Clock clock = Clock.fixed(Instant.parse("2026-12-16T10:00:00Z"), ZoneOffset.UTC);
        chatService = new ChatService(claudeClient, mcpClient, new ConversationStore(clock), detailsMapper, clock);

        when(mcpClient.listTools(anyString())).thenReturn(List.of(
                tool("list_courses", "Coach only. Lists every course.", true, false),
                tool("rename_course", "Coach only. Renames a course.", false, false),
                tool("remove_course_from_class", "Coach only. Unlinks a course.", false, true),
                tool("list_my_codelab_progress", "Student only. Lists my progress.", true, false),
                tool("get_class_overview", "Students and coaches. Returns a class with its students.", true, false),
                tool("get_class", "Students and coaches. Returns a class.", true, false)));
    }

    @Test
    void sendMessage_withoutTools_returnsTheReply() {
        claudeAnswers(text("Hello!"));

        ChatResponseDto response = send(COACH, null, "Hi");

        assertThat(response.reply()).isEqualTo("Hello!");
        assertThat(response.confirmation()).isNull();
        assertThat(response.conversationId()).isNotBlank();
    }

    @Test
    void sendMessage_readTool_isCalledRightAwayWithTheTokenOfTheUser() {
        when(mcpClient.callTool("list_courses", Map.of(), "coach-token")).thenReturn(new McpToolResult("[Java]", false));
        claudeAnswers(toolUse("t1", "list_courses", Map.of()), text("There is one course: Java."));

        ChatResponseDto response = send(COACH, null, "Which courses are there?");

        assertThat(response.reply()).isEqualTo("There is one course: Java.");
        assertThat(response.confirmation()).isNull();
        assertThat(lastMessageSentToClaude().toString()).contains("tool_result", "t1", "[Java]");
    }

    @Test
    void sendMessage_changeTool_isNotCalledButWaitsForAConfirmation() {
        List<ChatDetailDto> details = List.of(new ChatDetailDto("Course", "Java"));
        when(detailsMapper.toDetails(new ToolUse("t1", "rename_course", RENAME_INPUT), COACH)).thenReturn(details);

        ChatResponseDto response = askToRename();

        assertThat(response.reply()).isEqualTo("I will rename Java to Java advanced.");
        assertThat(response.confirmation().actions()).hasSize(1);
        assertThat(response.confirmation().actions().get(0).title()).isEqualTo("Rename course");
        assertThat(response.confirmation().actions().get(0).details()).isEqualTo(details);
        verify(mcpClient, never()).callTool(any(), any(), any());
    }

    @Test
    void confirm_approved_makesTheChangeExactlyAsShown() {
        when(mcpClient.callTool("rename_course", RENAME_INPUT, "coach-token")).thenReturn(new McpToolResult("ok", false));
        ChatResponseDto question = askToRename();
        claudeAnswers(text("Done."));

        ChatResponseDto response = confirm(COACH, question, true);

        assertThat(response.reply()).isEqualTo("Done.");
        verify(mcpClient, times(1)).callTool("rename_course", RENAME_INPUT, "coach-token");
    }

    @Test
    void confirm_declined_changesNothingAndTellsClaude() {
        ChatResponseDto question = askToRename();
        claudeAnswers(text("OK, I left it as it was."));

        confirm(COACH, question, false);

        verify(mcpClient, never()).callTool(any(), any(), any());
        assertThat(lastMessageSentToClaude().toString()).contains(ChatService.DECLINED_MESSAGE);
    }

    @Test
    void confirm_twice_makesTheChangeOnlyOnce() {
        when(mcpClient.callTool(any(), any(), any())).thenReturn(new McpToolResult("ok", false));
        ChatResponseDto question = askToRename();
        claudeAnswers(text("Done."));
        confirm(COACH, question, true);

        assertThatThrownBy(() -> confirm(COACH, question, true)).isInstanceOf(ConflictException.class);

        verify(mcpClient, times(1)).callTool(any(), any(), any());
    }

    @Test
    void confirm_withAnotherConfirmationId_changesNothing() {
        ChatResponseDto question = askToRename();

        assertThatThrownBy(() -> chatService.confirm(COACH,
                new ChatConfirmationRequestDto(question.conversationId(), "other", true)))
                .isInstanceOf(ConflictException.class);

        verify(mcpClient, never()).callTool(any(), any(), any());
    }

    @Test
    void confirm_byAnotherUser_isNotFoundAndChangesNothing() {
        ChatResponseDto question = askToRename();

        assertThatThrownBy(() -> confirm(STUDENT, question, true)).isInstanceOf(ConversationNotFoundException.class);

        verify(mcpClient, never()).callTool(any(), any(), any());
    }

    @Test
    void confirm_whenClaudeFailsAfterTheChange_stillTellsWhatHappened() {
        when(mcpClient.callTool(any(), any(), any())).thenReturn(new McpToolResult("ok", false));
        ChatResponseDto question = askToRename();
        when(claudeClient.createMessage(any(), any(), any())).thenThrow(new ChatUnavailableException("down"));

        ChatResponseDto response = confirm(COACH, question, true);

        assertThat(response.reply()).isEqualTo("Rename course: done.");
    }

    @Test
    void sendMessage_whileAChangeIsWaiting_cancelsTheChange() {
        ChatResponseDto question = askToRename();
        claudeAnswers(text("OK."));

        send(COACH, question.conversationId(), "No, wait");

        assertThat(lastMessageSentToClaude().toString()).contains(ChatService.DECLINED_MESSAGE, "No, wait");
        assertThatThrownBy(() -> confirm(COACH, question, true)).isInstanceOf(ConflictException.class);
        verify(mcpClient, never()).callTool(any(), any(), any());
    }

    @Test
    void sendMessage_readAndChangeInOneTurn_sendsBothResultsTogetherAfterTheConfirmation() {
        when(mcpClient.callTool(eq("list_courses"), any(), any())).thenReturn(new McpToolResult("[Java]", false));
        when(mcpClient.callTool(eq("rename_course"), any(), any())).thenReturn(new McpToolResult("renamed", false));
        claudeAnswers(new ClaudeResponse("tool_use", List.of(toolUseBlock("t1", "list_courses", Map.of()),
                                                             toolUseBlock("t2", "rename_course", RENAME_INPUT))));
        ChatResponseDto question = send(COACH, null, "Rename Java");
        claudeAnswers(text("Done."));

        confirm(COACH, question, true);

        assertThat(question.reply()).isEqualTo(ChatService.CONFIRM_REPLY);
        assertThat(lastMessageSentToClaude().toString()).contains("t1", "[Java]", "t2", "renamed");
    }

    @Test
    void sendMessage_destructiveTool_isMarkedAsDestructive() {
        claudeAnswers(toolUse("t1", "remove_course_from_class", Map.of("classId", 1, "courseId", 3)));

        assertThat(send(COACH, null, "Remove Java").confirmation().actions().get(0).destructive()).isTrue();
    }

    @Test
    void student_getsNoCoachToolsAndNoClassOverview() {
        claudeAnswers(text("Hi"));

        send(STUDENT, null, "Hi");

        assertThat(toolsSentToClaude()).containsExactly("list_my_codelab_progress", "get_class");
    }

    @Test
    void coach_getsNoStudentTools() {
        claudeAnswers(text("Hi"));

        send(COACH, null, "Hi");

        assertThat(toolsSentToClaude()).contains("rename_course", "get_class_overview")
                                       .doesNotContain("list_my_codelab_progress");
    }

    @Test
    void sendMessage_toolThatIsNotInTheList_isNeverCalled() {
        claudeAnswers(toolUse("t1", "rename_course", RENAME_INPUT), text("You cannot do that."));

        ChatResponseDto response = send(STUDENT, null, "Rename Java");

        assertThat(response.confirmation()).isNull();
        assertThat(lastMessageSentToClaude().toString()).contains(ChatService.UNKNOWN_TOOL_MESSAGE);
        verify(mcpClient, never()).callTool(any(), any(), any());
    }

    @Test
    void sendMessage_toolCallCutOffByMaxTokens_isNeverUsed() {
        claudeAnswers(new ClaudeResponse("max_tokens", List.of(toolUseBlock("t1", "rename_course", Map.of()))));

        ChatResponseDto response = send(COACH, null, "Rename Java");

        assertThat(response.confirmation()).isNull();
        assertThat(response.reply()).isEqualTo(ChatService.NO_ANSWER_REPLY);
    }

    @Test
    void sendMessage_endlessToolCalls_stopsAfterTheMaximum() {
        when(mcpClient.callTool(any(), any(), any())).thenReturn(new McpToolResult("[]", false));
        claudeAnswers(toolUse("t1", "list_courses", Map.of()));

        assertThat(send(COACH, null, "Loop").reply()).isEqualTo(ChatService.NO_ANSWER_REPLY);

        verify(claudeClient, times(ChatService.MAX_ROUNDS)).createMessage(any(), any(), any());
    }

    @Test
    void sendMessage_whenClaudeFails_theMessageCanBeSentAgain() {
        claudeAnswers(text("Hello"));
        String conversationId = send(COACH, null, "Hi").conversationId();
        when(claudeClient.createMessage(any(), any(), any()))
                .thenThrow(new ChatUnavailableException("down"))
                .thenReturn(text("There you go."));

        assertThatThrownBy(() -> send(COACH, conversationId, "Courses?")).isInstanceOf(ChatUnavailableException.class);
        send(COACH, conversationId, "Courses?");

        assertThat(messagesSentToClaude()).hasSize(3);
    }

    @Test
    void sendMessage_veryLongToolResult_isCutOff() {
        when(mcpClient.callTool(any(), any(), any()))
                .thenReturn(new McpToolResult("x".repeat(ChatService.MAX_RESULT_LENGTH + 1), false));
        claudeAnswers(toolUse("t1", "list_courses", Map.of()), text("Many."));

        send(COACH, null, "Courses?");

        assertThat(lastMessageSentToClaude().toString()).contains("[Result cut off");
    }

    @Test
    void chatUser_toString_hidesTheToken() {
        assertThat(COACH.toString()).doesNotContain("coach-token");
    }

    // ---------- helpers ----------

    private ChatResponseDto askToRename() {
        claudeAnswers(new ClaudeResponse("tool_use", List.of(
                Map.of("type", "text", "text", "I will rename Java to Java advanced."),
                toolUseBlock("t1", "rename_course", RENAME_INPUT))));
        return send(COACH, null, "Rename Java to Java advanced");
    }

    private ChatResponseDto send(ChatUser user, String conversationId, String message) {
        return chatService.sendMessage(user, new ChatMessageRequestDto(conversationId, message));
    }

    private ChatResponseDto confirm(ChatUser user, ChatResponseDto question, boolean approved) {
        return chatService.confirm(user, new ChatConfirmationRequestDto(question.conversationId(),
                                                                        question.confirmation().id(), approved));
    }

    private void claudeAnswers(ClaudeResponse first, ClaudeResponse... next) {
        when(claudeClient.createMessage(any(), any(), any())).thenReturn(first, next);
    }

    @SuppressWarnings("unchecked")
    private List<Map<String, Object>> messagesSentToClaude() {
        ArgumentCaptor<List<Map<String, Object>>> messages = ArgumentCaptor.forClass(List.class);
        verify(claudeClient, atLeastOnce()).createMessage(any(), any(), messages.capture());
        return messages.getValue();
    }

    private Map<String, Object> lastMessageSentToClaude() {
        List<Map<String, Object>> messages = messagesSentToClaude();
        return messages.get(messages.size() - 1);
    }

    @SuppressWarnings("unchecked")
    private List<String> toolsSentToClaude() {
        ArgumentCaptor<List<McpToolDefinition>> tools = ArgumentCaptor.forClass(List.class);
        verify(claudeClient, atLeastOnce()).createMessage(any(), tools.capture(), any());
        return tools.getValue().stream().map(McpToolDefinition::name).toList();
    }

    private static McpToolDefinition tool(String name, String description, boolean readOnly, boolean destructive) {
        return new McpToolDefinition(name, description, Map.of("type", "object"), readOnly, destructive);
    }

    private static ClaudeResponse text(String text) {
        return new ClaudeResponse("end_turn", List.of(Map.of("type", "text", "text", text)));
    }

    private static ClaudeResponse toolUse(String id, String name, Map<String, Object> input) {
        return new ClaudeResponse("tool_use", List.of(toolUseBlock(id, name, input)));
    }

    private static Map<String, Object> toolUseBlock(String id, String name, Map<String, Object> input) {
        return Map.of("type", "tool_use", "id", id, "name", name, "input", input);
    }
}
