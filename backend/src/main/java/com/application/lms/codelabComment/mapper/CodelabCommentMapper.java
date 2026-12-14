package com.application.lms.codelabComment.mapper;

import com.application.lms.codelabComment.domain.CodelabComment;
import com.application.lms.codelabComment.dtos.CodelabCommentResponseDto;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
public class CodelabCommentMapper {

    public CodelabCommentResponseDto toDto(CodelabComment comment) {
        return new CodelabCommentResponseDto(
                comment.getId(),
                comment.getCodelab().getId(),
                comment.getClassEnrollment().getId(),
                comment.getClassEnrollment().getStudent().getDisplayName(),
                comment.getAuthor().getId(),
                comment.getAuthor().getDisplayName(),
                comment.isWrittenByStudent(),
                comment.getContent(),
                comment.getCreatedAt(),
                comment.getUpdatedAt(),
                comment.isRead()
        );
    }

    public List<CodelabCommentResponseDto> toDto(List<CodelabComment> comments) {
        return comments.stream()
                       .map(this::toDto)
                       .toList();
    }
}