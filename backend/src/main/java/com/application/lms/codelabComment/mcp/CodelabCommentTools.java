package com.application.lms.codelabComment.mcp;

import com.application.lms.codelabComment.dtos.CodelabCommentRequestDto;
import com.application.lms.codelabComment.dtos.CodelabCommentResponseDto;
import com.application.lms.codelabComment.dtos.CommentNotificationResponseDto;
import com.application.lms.codelabComment.service.CodelabCommentService;
import com.application.lms.config.CurrentUser;
import org.springframework.ai.mcp.annotation.McpTool;
import org.springframework.ai.mcp.annotation.McpToolParam;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
public class CodelabCommentTools {

    private final CodelabCommentService codelabCommentService;
    private final CurrentUser currentUser;

    public CodelabCommentTools(CodelabCommentService codelabCommentService, CurrentUser currentUser) {
        this.codelabCommentService = codelabCommentService;
        this.currentUser = currentUser;
    }

    @McpTool(name = "get_my_codelab_comments",
            description = "Student only. Returns the comment thread between the logged-in student and their coaches "
                    + "on one codelab, oldest first. Get the codelab id from find_codelabs_by_name.",
            annotations = @McpTool.McpAnnotations(readOnlyHint = true, destructiveHint = false))
    public List<CodelabCommentResponseDto> getMyCodelabComments(
            @McpToolParam(description = "Id of the codelab, from find_codelabs_by_name", required = true) Long codelabId) {
        return codelabCommentService.getMyComments(currentUser.keycloakId(), codelabId);
    }

    @McpTool(name = "add_my_codelab_comment",
            description = "Student only. Posts a comment from the logged-in student on a codelab; their coaches will see it. "
                    + "Requires the student to be in a class. Show the exact text to the user and get their approval before calling.",
            annotations = @McpTool.McpAnnotations(readOnlyHint = false, destructiveHint = false))
    public CodelabCommentResponseDto addMyCodelabComment(
            @McpToolParam(description = "Id of the codelab, from find_codelabs_by_name", required = true) Long codelabId,
            @McpToolParam(description = "Text of the comment, max 2000 characters", required = true) String content) {
        return codelabCommentService.addStudentComment(currentUser.keycloakId(), codelabId,
                                                       new CodelabCommentRequestDto(content));
    }

    @McpTool(name = "list_my_unread_comments",
            description = "Student only. Lists codelabs where a coach wrote comments the student has not read yet, "
                    + "with the number of unread comments and the latest one.",
            annotations = @McpTool.McpAnnotations(readOnlyHint = true, destructiveHint = false))
    public List<CommentNotificationResponseDto> listMyUnreadComments() {
        return codelabCommentService.getUnreadNotificationsForStudent(currentUser.keycloakId());
    }

    @McpTool(name = "get_codelab_comments_for_coach",
            description = "Coach only. Returns all comments on one codelab from students in the classes the logged-in "
                    + "coach teaches. Each comment has an enrollmentId and studentName: use enrollmentId to reply.",
            annotations = @McpTool.McpAnnotations(readOnlyHint = true, destructiveHint = false))
    public List<CodelabCommentResponseDto> getCodelabCommentsForCoach(
            @McpToolParam(description = "Id of the codelab, from find_codelabs_by_name", required = true) Long codelabId) {
        return codelabCommentService.getCommentsForCoach(currentUser.keycloakId(), codelabId);
    }

    @McpTool(name = "reply_to_student_comment",
            description = "Coach only. Posts a reply in one student's comment thread on a codelab. Only works for "
                    + "students in a class the coach teaches. Get enrollmentId from get_codelab_comments_for_coach or "
                    + "list_unread_student_comments. Show the exact text to the user and get their approval before calling.",
            annotations = @McpTool.McpAnnotations(readOnlyHint = false, destructiveHint = false))
    public CodelabCommentResponseDto replyToStudentComment(
            @McpToolParam(description = "Id of the codelab", required = true) Long codelabId,
            @McpToolParam(description = "Enrollment id of the student's thread", required = true) Long enrollmentId,
            @McpToolParam(description = "Text of the reply, max 2000 characters", required = true) String content) {
        return codelabCommentService.addCoachReply(currentUser.keycloakId(), codelabId, enrollmentId,
                                                   new CodelabCommentRequestDto(content));
    }

    @McpTool(name = "list_unread_student_comments",
            description = "Coach only. Lists comment threads where students of the coach's classes wrote comments "
                    + "the coach has not read yet, with student name, codelab and the latest comment.",
            annotations = @McpTool.McpAnnotations(readOnlyHint = true, destructiveHint = false))
    public List<CommentNotificationResponseDto> listUnreadStudentComments() {
        return codelabCommentService.getUnreadNotificationsForCoach(currentUser.keycloakId());
    }

    @McpTool(name = "mark_comment_thread_as_read",
            description = "Students and coaches. Marks the other side's comments in one thread as read, so they "
                    + "disappear from the unread lists. Only call it when the user asks to.",
            annotations = @McpTool.McpAnnotations(readOnlyHint = false, destructiveHint = false, idempotentHint = true))
    public String markCommentThreadAsRead(
            @McpToolParam(description = "Id of the codelab", required = true) Long codelabId,
            @McpToolParam(description = "Enrollment id of the thread, from the comments or unread lists", required = true)
            Long enrollmentId) {
        codelabCommentService.markThreadAsRead(currentUser.keycloakId(), codelabId, enrollmentId);
        return "Thread of enrollment " + enrollmentId + " on codelab " + codelabId + " is marked as read.";
    }
}