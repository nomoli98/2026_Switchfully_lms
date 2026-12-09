package com.application.lms.classEnrollment.controller;

import com.application.lms.classEnrollment.dtos.ClassEnrollmentRequestDto;
import com.application.lms.classEnrollment.dtos.ClassEnrollmentResponseDto;
import com.application.lms.classEnrollment.service.ClassEnrollmentService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping(path = "class-enrollments")
public class ClassEnrollmentController {

    private final ClassEnrollmentService classEnrollmentService;

    public ClassEnrollmentController(ClassEnrollmentService classEnrollmentService) {
        this.classEnrollmentService = classEnrollmentService;
    }

    @GetMapping(path = "/me", produces = "application/json")
    @PreAuthorize("hasAuthority('student')")
    public ResponseEntity<ClassEnrollmentResponseDto> getCurrentEnrollment(@AuthenticationPrincipal Jwt jwt) {
        return classEnrollmentService.getCurrentEnrollment(jwt.getSubject())
                                     .map(ResponseEntity::ok)
                                     .orElseGet(() -> ResponseEntity.noContent().build());
    }

    @PostMapping(consumes = "application/json", produces = "application/json")
    @PreAuthorize("hasAuthority('student')")
    @ResponseStatus(HttpStatus.CREATED)
    public ClassEnrollmentResponseDto createClassEnrollment(@AuthenticationPrincipal Jwt jwt,
                                                            @Valid @RequestBody ClassEnrollmentRequestDto request) {
        return classEnrollmentService.enrollStudent(jwt.getSubject(), request.classId());
    }
}
