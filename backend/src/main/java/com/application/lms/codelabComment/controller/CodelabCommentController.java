package com.application.lms.codelabComment.controller;

import com.application.lms.codelabComment.dtos.CodelabCommentRequestDto;
import com.application.lms.codelabComment.dtos.CodelabCommentResponseDto;
import com.application.lms.codelabComment.service.CodelabCommentService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping(path = "codelabs/{codelabId}/comments")
public class CodelabCommentController {

    private final CodelabCommentService codelabCommentService;

    public CodelabCommentController(CodelabCommentService codelabCommentService) {
        this.codelabCommentService = codelabCommentService;
    }

    @GetMapping(path = "/me", produces = "application/json")
    @PreAuthorize("hasAuthority('student')")
    public List<CodelabCommentResponseDto> getMyComments(@AuthenticationPrincipal Jwt jwt,
                                                         @PathVariable("codelabId") Long codelabId) {
        return codelabCommentService.getMyComments(jwt.getSubject(), codelabId);
    }

    @PostMapping(path = "/me", consumes = "application/json", produces = "application/json")
    @PreAuthorize("hasAuthority('student')")
    @ResponseStatus(HttpStatus.CREATED)
    public CodelabCommentResponseDto addMyComment(@AuthenticationPrincipal Jwt jwt,
                                                  @PathVariable("codelabId") Long codelabId,
                                                  @Valid @RequestBody CodelabCommentRequestDto requestDto) {
        return codelabCommentService.addStudentComment(jwt.getSubject(), codelabId, requestDto);
    }

    @GetMapping(produces = "application/json")
    @PreAuthorize("hasAuthority('coach')")
    public List<CodelabCommentResponseDto> getCommentsForCoach(@AuthenticationPrincipal Jwt jwt,
                                                               @PathVariable("codelabId") Long codelabId) {
        return codelabCommentService.getCommentsForCoach(jwt.getSubject(), codelabId);
    }

    @PostMapping(path = "/enrollments/{enrollmentId}", consumes = "application/json", produces = "application/json")
    @PreAuthorize("hasAuthority('coach')")
    @ResponseStatus(HttpStatus.CREATED)
    public CodelabCommentResponseDto replyToStudent(@AuthenticationPrincipal Jwt jwt,
                                                    @PathVariable("codelabId") Long codelabId,
                                                    @PathVariable("enrollmentId") Long enrollmentId,
                                                    @Valid @RequestBody CodelabCommentRequestDto requestDto) {
        return codelabCommentService.addCoachReply(jwt.getSubject(), codelabId, enrollmentId, requestDto);
    }

    @PutMapping(path = "/enrollments/{enrollmentId}/read")
    @PreAuthorize("hasAnyAuthority('student', 'coach')")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void markThreadAsRead(@AuthenticationPrincipal Jwt jwt,
                                 @PathVariable("codelabId") Long codelabId,
                                 @PathVariable("enrollmentId") Long enrollmentId) {
        codelabCommentService.markThreadAsRead(jwt.getSubject(), codelabId, enrollmentId);
    }
}