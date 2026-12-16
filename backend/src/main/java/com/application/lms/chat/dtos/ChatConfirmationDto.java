package com.application.lms.chat.dtos;

import java.util.List;

public record ChatConfirmationDto(String id, List<ChatActionDto> actions) {
}
