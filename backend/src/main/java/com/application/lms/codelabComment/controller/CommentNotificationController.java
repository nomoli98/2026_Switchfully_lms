package com.application.lms.codelabComment.controller;

import com.application.lms.codelabComment.dtos.CommentNotificationResponseDto;
import com.application.lms.codelabComment.service.CodelabCommentService;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping(path = "comment-notifications")
public class CommentNotificationController {

    private static final String COACH = "coach";

    private final CodelabCommentService codelabCommentService;

    public CommentNotificationController(CodelabCommentService codelabCommentService) {
        this.codelabCommentService = codelabCommentService;
    }

    @GetMapping(produces = "application/json")
    @PreAuthorize("hasAnyAuthority('student', 'coach')")
    public List<CommentNotificationResponseDto> getUnreadNotifications(@AuthenticationPrincipal Jwt jwt,
                                                                       Authentication authentication) {
        String keycloakId = jwt.getSubject();
        boolean isCoach = authentication.getAuthorities().stream()
                                        .map(GrantedAuthority::getAuthority)
                                        .anyMatch(COACH::equals);
        return isCoach
                ? codelabCommentService.getUnreadNotificationsForCoach(keycloakId)
                : codelabCommentService.getUnreadNotificationsForStudent(keycloakId);
    }
}