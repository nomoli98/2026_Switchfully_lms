package com.application.lms.chat.dtos;

import java.util.List;

public record ChatActionDto(String title, boolean destructive, List<ChatDetailDto> details) {
}
