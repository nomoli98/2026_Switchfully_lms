package com.application.lms.course.controller;

import com.application.lms.course.dtos.CourseRequestDto;
import com.application.lms.course.dtos.CourseResponseDto;
import com.application.lms.course.dtos.CourseSummaryResponseDto;
import com.application.lms.course.dtos.UpdateCourseNameRequestDto;
import com.application.lms.course.service.CourseService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping(path = "courses")
public class CourseController {
    private final CourseService courseService;

    public CourseController(CourseService courseService) {this.courseService = courseService;}

    @GetMapping(path = "/class/{id}", produces = "application/json")
//    @PreAuthorize("hasAnyAuthority('coach', 'student')")
    public List<CourseSummaryResponseDto> getAllCoursesByClass(@PathVariable("id") Long classId) {
        return courseService.getAllCoursesByClass(classId);
    }

    @PostMapping(consumes = "application/json", produces = "application/json")
//    @PreAuthorize("hasAuthority('coach')")
    @ResponseStatus(HttpStatus.CREATED)
    public CourseResponseDto createCourse(@RequestBody CourseRequestDto requestDto) {
        return courseService.createCourse(requestDto);
    }

    @GetMapping(path = "/{id}", produces = "application/json")
    @PreAuthorize("hasAnyAuthority('coach', 'student')")
    public CourseResponseDto getCourse(@PathVariable("id") Long courseId) {
        return courseService.getCourseById(courseId);
    }

    @PutMapping(path = "/{id}", produces = "application/json", consumes = "application/json")
    @PreAuthorize("hasAuthority('coach')")
    public CourseResponseDto updateCourse(@PathVariable("id") Long courseId,
                                          @Valid @RequestBody UpdateCourseNameRequestDto updateDto) {
        return courseService.updateCourse(courseId, updateDto);
    }
}
