package com.application.lms.course.controller;

import com.application.lms.course.dtos.CourseRequestDto;
import com.application.lms.course.dtos.CourseResponseDto;
import com.application.lms.course.dtos.CourseSummaryResponseDto;
import com.application.lms.course.service.CourseService;
import com.application.lms.schoolClass.dtos.SchoolClassRequestDto;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping(path = "courses")
public class CourseContoller {
    private final CourseService courseService;

    public CourseContoller(CourseService courseService) {this.courseService = courseService;}

    @GetMapping(path = "/{id}", produces = "application/json")
    @PreAuthorize("hasAnyRole('coach', 'student')")
    public List<CourseSummaryResponseDto> getAllCoursesByClass(@PathVariable("id") Long classId) {
        return courseService.getAllCoursesByClass(classId);
    }

    @PostMapping(consumes = "application/json", produces = "application/json")
    @PreAuthorize("hasAuthority('coach')")
    @ResponseStatus(HttpStatus.CREATED)
    public CourseResponseDto createCourse(@RequestBody CourseRequestDto requestDto) {
        return courseService.createCourse(requestDto);
    }
}
