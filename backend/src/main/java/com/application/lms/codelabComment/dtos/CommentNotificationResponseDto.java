package com.application.lms.codelabComment.dtos;

import java.time.LocalDateTime;

public record CommentNotificationResponseDto(Long codelabId,
                                             String codelabName,
                                             Long enrollmentId,
                                             String studentName,
                                             int unreadCount,
                                             String latestAuthorName,
                                             String latestContent,
                                             LocalDateTime latestCreatedAt) {
}