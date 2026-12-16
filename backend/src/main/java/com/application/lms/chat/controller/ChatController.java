package com.application.lms.chat.controller;

import com.application.lms.chat.domain.ChatUser;
import com.application.lms.chat.dtos.ChatConfirmationRequestDto;
import com.application.lms.chat.dtos.ChatMessageRequestDto;
import com.application.lms.chat.dtos.ChatResponseDto;
import com.application.lms.chat.service.ChatService;
import jakarta.validation.Valid;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.stream.Collectors;

@RestController
@RequestMapping(path = "chat")
public class ChatController {

    private final ChatService chatService;

    public ChatController(ChatService chatService) {
        this.chatService = chatService;
    }

    @PostMapping(path = "/messages", consumes = "application/json", produces = "application/json")
    public ChatResponseDto sendMessage(JwtAuthenticationToken authentication,
                                       @Valid @RequestBody ChatMessageRequestDto requestDto) {
        return chatService.sendMessage(userOf(authentication), requestDto);
    }

    @PostMapping(path = "/confirmations", consumes = "application/json", produces = "application/json")
    public ChatResponseDto confirm(JwtAuthenticationToken authentication,
                                   @Valid @RequestBody ChatConfirmationRequestDto requestDto) {
        return chatService.confirm(userOf(authentication), requestDto);
    }

    private static ChatUser userOf(JwtAuthenticationToken authentication) {
        return new ChatUser(authentication.getToken().getSubject(),
                            authentication.getToken().getTokenValue(),
                            authentication.getAuthorities().stream()
                                          .map(GrantedAuthority::getAuthority)
                                          .collect(Collectors.toUnmodifiableSet()));
    }
}
