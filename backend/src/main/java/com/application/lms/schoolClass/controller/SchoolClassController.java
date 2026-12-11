package com.application.lms.schoolClass.controller;

import com.application.lms.schoolClass.dtos.*;
import com.application.lms.schoolClass.service.SchoolClassService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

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
    public List<SchoolClassSummaryResponseDto> getAllClassesByCoach(
            @AuthenticationPrincipal Jwt jwt) {
        return schoolClassService.getAllClassesByCoach(jwt.getSubject());
    }

    @GetMapping(path = "/enrolled", produces = "application/json")
    @PreAuthorize("hasAuthority('student')")
    public List<SchoolClassSummaryResponseDto> getAllClassesByStudent(@AuthenticationPrincipal Jwt jwt) {
        return schoolClassService.getAllClassesByStudent(jwt.getSubject());
    }

    @GetMapping(path = "/future", produces = "application/json")
    @PreAuthorize("hasAuthority('student')")
    public List<SchoolClassResponseDto> getAllFutureClasses() {
        return schoolClassService.getAllFutureClasses();
    }

    @GetMapping(path = "/all", produces = "application/json")
    @PreAuthorize("hasAuthority('coach')")
    public List<SchoolClassSummaryResponseDto> getAllClasses() {
        return schoolClassService.getAllClasses();
    }

    @PostMapping(consumes = "application/json", produces = "application/json")
    @PreAuthorize("hasAuthority('coach')")
    @ResponseStatus(HttpStatus.CREATED)
    public SchoolClassResponseDto createClass(@AuthenticationPrincipal Jwt jwt, @RequestBody
    SchoolClassRequestDto requestDto) {
        return schoolClassService.createSchoolClass(requestDto, jwt.getSubject());
    }

    @GetMapping(path = "/{id}", produces = "application/json")
    @PreAuthorize("hasAnyAuthority('coach', 'student')")
    public SchoolClassResponseDto getClass(@PathVariable("id") Long classId) {
        return schoolClassService.getClassById(classId);
    }

    @PutMapping(path = "/{id}", produces = "application/json", consumes = "application/json")
    @PreAuthorize("hasAuthority('coach')")
    public SchoolClassResponseDto updateClass(@PathVariable("id") Long classId,
                                              @Valid @RequestBody UpdateClassNameRequestDto updateDto) {
        return schoolClassService.updateClass(classId, updateDto);
    }

    @GetMapping(path = "{id}/overview", produces = "application/json")
    @PreAuthorize("hasAnyAuthority('coach', 'student')")
    public SchoolClassOverviewResponseDto getClassOverview(@PathVariable("id") Long classId) {
        return schoolClassService.getClassOverviewById(classId);
    }
}
