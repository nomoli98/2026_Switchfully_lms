package com.application.lms.codelabProgress.controller;

import com.application.lms.codelabProgress.dtos.ClassProgressDto;
import com.application.lms.codelabProgress.dtos.CodelabProgressResponseDto;
import com.application.lms.codelabProgress.dtos.CodelabProgressUpdateRequestDto;
import com.application.lms.codelabProgress.dtos.StudentProgressOverviewDto;
import com.application.lms.codelabProgress.service.CodelabProgressService;
import com.application.lms.user.dtos.UserKeycloakDto;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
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
    @ResponseStatus(HttpStatus.OK)
    public CodelabProgressResponseDto updateCodelabProgress(
            @AuthenticationPrincipal Jwt jwt,
            @PathVariable("id") Long codelabProgressId,
            @Valid @RequestBody CodelabProgressUpdateRequestDto updateDto) {
        return codelabProgressService.updateCodelabProgress(codelabProgressId,
                UserKeycloakDto.from(jwt).keycloakId(),
                updateDto);
    }

    @GetMapping(path = "student/mine")
    public List<CodelabProgressResponseDto> getMyCodelabProgress(
            @AuthenticationPrincipal Jwt jwt) {
        return codelabProgressService.getAllProgressesByStudentKeycloakId(UserKeycloakDto.from(jwt)
                .keycloakId());
    }

    @GetMapping(path = "/student/{id}")
    public List<CodelabProgressResponseDto> getAllProgressByStudent(
            @PathVariable("id") Long studentId) {
        return codelabProgressService.getAllProgressesByStudent(studentId);
    }

    @GetMapping(path = "/coach/{id}")
    public List<CodelabProgressResponseDto> getAllProgressByCoach(
            @PathVariable("id") Long coachId) {
        return codelabProgressService.getAllProgressesByCoach(coachId);
    }

    @GetMapping(path = "/coach/mine")
    public List<CodelabProgressResponseDto> getAllProgressByCoach(
            @AuthenticationPrincipal Jwt jwt) {
        return codelabProgressService.getAllProgressesByCoachKeycloakId(UserKeycloakDto.from(jwt)
                .keycloakId());
    }

    @GetMapping(path = "/codelab/{id}")
    public List<CodelabProgressResponseDto> getAllProgressByCodelabs(
            @PathVariable("id") Long codelabId) {
        return codelabProgressService.getAllProgressesByCodelabs(codelabId);
    }

    @GetMapping(path = "/class/{id}")
    public List<CodelabProgressResponseDto> getAllProgressBySchoolClass(
            @PathVariable("id") Long classId) {
        return codelabProgressService.getAllProgressesBySchoolClass(classId);
    }

    @GetMapping(path = "average/coach", produces = "application/json")
    public List<ClassProgressDto> getProgressAveragesOfMyClasses(@AuthenticationPrincipal Jwt jwt) {
        return codelabProgressService.getProgressOfCoachClasses(jwt.getSubject());
    }

    @GetMapping(path = "average/classes/{classId}", produces = "application/json")
    public ClassProgressDto getClassProgressAverages(@PathVariable("classId") Long classId) {
        return codelabProgressService.getClassProgress(classId);
    }

    @GetMapping(path = "average/classes/{classId}/students/{studentId}", produces = "application/json")
    public StudentProgressOverviewDto getStudentProgressAverages(@PathVariable("classId") Long classId,
                                                                 @PathVariable("studentId") Long studentId) {
        return codelabProgressService.getStudentProgress(classId, studentId);
    }

    @GetMapping(path = "average/me", produces = "application/json")
    public StudentProgressOverviewDto getMyProgressAverages(@AuthenticationPrincipal Jwt jwt) {
        return codelabProgressService.getMyProgress(jwt.getSubject());
    }

}
