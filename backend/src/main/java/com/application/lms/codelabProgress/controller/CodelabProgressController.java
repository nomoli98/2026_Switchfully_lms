package com.application.lms.codelabProgress.controller;

import com.application.lms.codelabProgress.dtos.CodelabProgressResponseDto;
import com.application.lms.codelabProgress.dtos.CodelabProgressUpdateRequestDto;
import com.application.lms.codelabProgress.service.CodelabProgressService;
import com.application.lms.user.dtos.UserKeycloakDto;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

import com.application.lms.codelabProgress.dtos.ClassProgressDto;
import com.application.lms.codelabProgress.dtos.StudentProgressOverviewDto;
import com.application.lms.codelabProgress.service.CodelabProgressService;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping(path = "progress")
public class CodelabProgressController {

    private final CodelabProgressService codelabProgressService;

    public CodelabProgressController(CodelabProgressService codelabProgressService) {
        this.codelabProgressService = codelabProgressService;
    }

    @PutMapping(path = "/{id}/edit", consumes = "application/json", produces = "application/json")
    @PreAuthorize("hasAuthority('student')")
    @ResponseStatus(HttpStatus.OK)
    public CodelabProgressResponseDto updateCodelabProgress(
            @PathVariable("id") Long codelabProgressId,
            @Valid @RequestBody
            CodelabProgressUpdateRequestDto updateDto) {
        return codelabProgressService.updateCodelabProgress(codelabProgressId, updateDto);
    }

    @GetMapping(path = "student/mine")
    @PreAuthorize("hasAuthority('student')")
    public List<CodelabProgressResponseDto> getMyCodelabProgress(
            @AuthenticationPrincipal Jwt jwt) {
        return codelabProgressService.getAllProgressesByStudentKeycloakId(UserKeycloakDto.from(jwt)
                                                                                         .keycloakId());
    }

    @GetMapping(path = "/student/{id}")
    @PreAuthorize("hasAuthority('coach')")
    public List<CodelabProgressResponseDto> getAllProgressByStudent(
            @PathVariable("id") Long studentId) {
        return codelabProgressService.getAllProgressesByStudent(studentId);
    }

    @GetMapping(path = "/coach/{id}")
    @PreAuthorize("hasAuthority('coach')")
    public List<CodelabProgressResponseDto> getAllProgressByCoach(
            @PathVariable("id") Long coachId) {
        return codelabProgressService.getAllProgressesByCoach(coachId);
    }

    @GetMapping(path = "/coach/mine")
    @PreAuthorize("hasAuthority('coach')")
    public List<CodelabProgressResponseDto> getAllProgressByCoach(
            @AuthenticationPrincipal Jwt jwt) {
        return codelabProgressService.getAllProgressesByCoachKeycloakId(UserKeycloakDto.from(jwt)
                                                                                       .keycloakId());
    }

    @GetMapping(path = "/codelab/{id}")
    @PreAuthorize("hasAuthority('coach')")
    public List<CodelabProgressResponseDto> getAllProgressByCodelabs(
            @PathVariable("id") Long codelabId) {
        return codelabProgressService.getAllProgressesByCodelabs(codelabId);
    }

    @GetMapping(path = "/class/{id}")
    @PreAuthorize("hasAuthority('coach')")
    public List<CodelabProgressResponseDto> getAllProgressBySchoolClass(
            @PathVariable("id") Long classId) {
        return codelabProgressService.getAllProgressesBySchoolClass(classId);
    }

    @GetMapping(path = "average/coach", produces = "application/json")
    @PreAuthorize("hasAuthority('coach')")
    public List<ClassProgressDto> getProgressOfMyClasses(@AuthenticationPrincipal Jwt jwt) {
        return codelabProgressService.getProgressOfCoachClasses(jwt.getSubject());
    }

    @GetMapping(path = "average/classes/{classId}", produces = "application/json")
    @PreAuthorize("hasAuthority('coach')")
    public ClassProgressDto getClassProgress(@PathVariable("classId") Long classId) {
        return codelabProgressService.getClassProgress(classId);
    }

    @GetMapping(path = "average/classes/{classId}/students/{studentId}", produces = "application/json")
    @PreAuthorize("hasAuthority('coach')")
    public StudentProgressOverviewDto getStudentProgress(@PathVariable("classId") Long classId,
                                                         @PathVariable("studentId") Long studentId) {
        return codelabProgressService.getStudentProgress(classId, studentId);
    }

    @GetMapping(path = "average/me", produces = "application/json")
    @PreAuthorize("hasAuthority('student')")
    public StudentProgressOverviewDto getMyProgress(@AuthenticationPrincipal Jwt jwt) {
        return codelabProgressService.getMyProgress(jwt.getSubject());
    }

}
