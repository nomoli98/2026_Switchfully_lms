package com.application.lms.codelabComment.dtos;

import java.time.LocalDateTime;

public record CodelabCommentResponseDto(Long id,
                                        Long codelabId,
                                        Long enrollmentId,
                                        String studentName,
                                        Long authorId,
                                        String authorName,
                                        boolean writtenByStudent,
                                        String content,
                                        LocalDateTime createdAt,
                                        LocalDateTime updatedAt,
                                        boolean read) {
}