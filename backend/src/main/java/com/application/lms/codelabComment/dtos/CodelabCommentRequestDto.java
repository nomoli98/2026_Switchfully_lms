package com.application.lms.codelabComment.dtos;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record CodelabCommentRequestDto(@NotBlank @Size(max = 2000) String content) {
}