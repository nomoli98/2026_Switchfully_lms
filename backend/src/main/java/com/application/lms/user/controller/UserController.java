package com.application.lms.user.controller;

import com.application.lms.user.dtos.UpdateDisplayNameRequestDto;
import com.application.lms.user.dtos.UserKeycloakDto;
import com.application.lms.user.dtos.UserResponseDto;
import com.application.lms.user.service.UserService;
import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping(path = "users")
public class UserController {

    private final UserService userService;

    public UserController(UserService userService) {
        this.userService = userService;
    }

    @GetMapping(path = "/me", produces = "application/json")
    public UserResponseDto getUser(@AuthenticationPrincipal Jwt jwt) {
        return userService.getOrCreateUser(UserKeycloakDto.from(jwt));
    }

    @PatchMapping(path = "/me", consumes = "application/json", produces = "application/json")
    public UserResponseDto updateDisplayName(@AuthenticationPrincipal Jwt jwt,
                                             @Valid @RequestBody UpdateDisplayNameRequestDto request) {
        return userService.updateDisplayName(jwt.getSubject(), request);
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAuthority('coach')")
    public UserResponseDto getUser(@PathVariable Long id) {
        return userService.findById(id);
    }
}
