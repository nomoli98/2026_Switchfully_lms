package com.application.lms.codelabComment.dtos;

import java.time.LocalDateTime;

// CHANGED: added classId, studentId and subModuleId, used to show the "new comments" pills.
// subModuleId is null when the codelab is not in a sub module.
public record CommentNotificationResponseDto(Long codelabId,
                                             String codelabName,
                                             Long enrollmentId,
                                             String studentName,
                                             int unreadCount,
                                             String latestAuthorName,
                                             String latestContent,
                                             LocalDateTime latestCreatedAt,
                                             Long classId,
                                             Long studentId,
                                             Long subModuleId) {
}