package com.application.lms.chat.dtos;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

/** confirmationId ties the click to the exact changes that were shown to the user. */
public record ChatConfirmationRequestDto(@NotBlank String conversationId,
                                         @NotBlank String confirmationId,
                                         @NotNull Boolean approved) {
}
