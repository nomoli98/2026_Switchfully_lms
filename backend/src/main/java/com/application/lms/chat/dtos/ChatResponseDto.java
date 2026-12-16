package com.application.lms.chat.dtos;

/** confirmation is null unless the assistant wants to change data: nothing is changed before the user confirms. */
public record ChatResponseDto(String conversationId, String reply, ChatConfirmationDto confirmation) {
}
