package com.application.lms.studentProfile.controller;

import com.application.lms.studentProfile.dtos.StudentCodelabDto;
import com.application.lms.studentProfile.dtos.StudentProfileDto;
import com.application.lms.studentProfile.service.StudentProfileService;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping(path = "users/{studentId}")
@PreAuthorize("hasAuthority('coach')")
public class StudentProfileController {

    private final StudentProfileService studentProfileService;

    public StudentProfileController(StudentProfileService studentProfileService) {
        this.studentProfileService = studentProfileService;
    }

    @GetMapping(path = "profile", produces = "application/json")
    public StudentProfileDto getProfile(@PathVariable("studentId") Long studentId) {
        return studentProfileService.getProfile(studentId);
    }

    @GetMapping(path = "sub-modules/{subModuleId}/codelabs", produces = "application/json")
    public List<StudentCodelabDto> getCodelabs(@PathVariable("studentId") Long studentId,
                                               @PathVariable("subModuleId") Long subModuleId) {
        return studentProfileService.getCodelabs(studentId, subModuleId);
    }
}
