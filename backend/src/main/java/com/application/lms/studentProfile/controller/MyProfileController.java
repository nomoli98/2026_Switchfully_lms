package com.application.lms.studentProfile.controller;

import com.application.lms.studentProfile.dtos.StudentCodelabDto;
import com.application.lms.studentProfile.dtos.StudentProfileDto;
import com.application.lms.studentProfile.service.StudentProfileService;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/** The same data as {@link StudentProfileController}, for the logged in student. */
@RestController
@RequestMapping(path = "users/me")
@PreAuthorize("hasAuthority('student')")
public class MyProfileController {

    private final StudentProfileService studentProfileService;

    public MyProfileController(StudentProfileService studentProfileService) {
        this.studentProfileService = studentProfileService;
    }

    @GetMapping(path = "profile", produces = "application/json")
    public StudentProfileDto getMyProfile(@AuthenticationPrincipal Jwt jwt) {
        return studentProfileService.getMyProfile(jwt.getSubject());
    }

    @GetMapping(path = "sub-modules/{subModuleId}/codelabs", produces = "application/json")
    public List<StudentCodelabDto> getMyCodelabs(@AuthenticationPrincipal Jwt jwt,
                                                 @PathVariable("subModuleId") Long subModuleId) {
        return studentProfileService.getMyCodelabs(jwt.getSubject(), subModuleId);
    }
}
