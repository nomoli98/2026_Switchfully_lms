package com.application.lms.chat.dtos;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/** conversationId is null for the first message of a conversation. */
public record ChatMessageRequestDto(String conversationId, @NotBlank @Size(max = 2000) String message) {
}
