package com.application.lms.schoolClassCoach.controller;

import com.application.lms.schoolClassCoach.dtos.AssignCoachesRequestDto;
import com.application.lms.schoolClassCoach.dtos.AssignableCoachResponseDto;
import com.application.lms.schoolClassCoach.service.SchoolClassCoachService;
import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping(path = "class")
public class SchoolClassCoachController {

    private final SchoolClassCoachService schoolClassCoachService;

    public SchoolClassCoachController(SchoolClassCoachService schoolClassCoachService) {
        this.schoolClassCoachService = schoolClassCoachService;
    }

    @GetMapping(path = "/{classId}/assignable-coaches", produces = "application/json")
    @PreAuthorize("hasAuthority('coach')")
    public List<AssignableCoachResponseDto> getAssignableCoaches(@PathVariable("classId") Long classId,
                                                                 @AuthenticationPrincipal Jwt jwt) {
        return schoolClassCoachService.getAssignableCoaches(classId, jwt.getSubject());
    }

    @PostMapping(path = "/{classId}/coaches", consumes = "application/json")
    @PreAuthorize("hasAuthority('coach')")
    public void addCoaches(@PathVariable("classId") Long classId,
                           @Valid @RequestBody AssignCoachesRequestDto requestDto,
                           @AuthenticationPrincipal Jwt jwt) {
        schoolClassCoachService.addCoaches(classId, requestDto.keycloakIds(), jwt.getSubject());
    }

    @DeleteMapping(path = "/{classId}/coach/{coachId}")
    @PreAuthorize("hasAuthority('coach')")
    public void removeCoach(@PathVariable("classId") Long classId,
                            @PathVariable("coachId") Long coachId,
                            @AuthenticationPrincipal Jwt jwt) {
        schoolClassCoachService.removeCoach(classId, coachId, jwt.getSubject());
    }
}