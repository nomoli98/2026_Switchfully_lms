package com.application.lms.schoolClass.controller;

import com.application.lms.schoolClass.dtos.SchoolClassSummaryResponseDto;
import com.application.lms.schoolClass.service.SchoolClassService;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping(path = "classes")
public class SchoolClassController {

    private final SchoolClassService schoolClassService;

    public SchoolClassController(SchoolClassService schoolClassService) {
        this.schoolClassService = schoolClassService;
    }

    @GetMapping(path = "/mine", produces = "application/json")
    @PreAuthorize("hasAuthority('coach')")
    public List<SchoolClassSummaryResponseDto> getAllClassesByCoach(@AuthenticationPrincipal Jwt jwt) {
        return schoolClassService.getAllClassesByCoach(jwt.getSubject());
    }
}
