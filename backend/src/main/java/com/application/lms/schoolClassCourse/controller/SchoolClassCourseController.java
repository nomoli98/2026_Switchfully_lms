package com.application.lms.schoolClassCourse.controller;

import com.application.lms.course.dtos.CourseSummaryResponseDto;
import com.application.lms.schoolClassCourse.dtos.AssignCoursesRequestDto;
import com.application.lms.schoolClassCourse.service.SchoolClassCourseService;
import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping(path = "class")
public class SchoolClassCourseController {

    private final SchoolClassCourseService classCourseService;

    public SchoolClassCourseController(
            SchoolClassCourseService classCourseService) {
        this.classCourseService = classCourseService;
    }

    @GetMapping(path = "/{classId}/courses", produces = "application/json")
    @PreAuthorize("hasAnyAuthority('coach', 'student')")
    public List<CourseSummaryResponseDto> getAllCoursesByClass(@PathVariable("classId") Long classId) {
        return classCourseService.getAllCoursesByClass(classId);
    }

    @PostMapping(path="/{classId}/course/{courseId}")
    @PreAuthorize("hasAuthority('coach')")
    public void addCourseToClass(@PathVariable("classId") Long classId, @PathVariable("courseId") Long courseId){
        classCourseService.addCourseToClass(classId, courseId);
    }

    @PostMapping(path = "/{classId}/courses", consumes = "application/json")
    @PreAuthorize("hasAuthority('coach')")
    public void addCoursesToClass(@PathVariable("classId") Long classId,
                                  @Valid @RequestBody AssignCoursesRequestDto requestDto) {
        classCourseService.addCoursesToClass(classId, requestDto.courseIds());
    }

    @DeleteMapping(path="/{classId}/course/{courseId}")
    @PreAuthorize("hasAuthority('coach')")
    public void removeCourseFromClass(@PathVariable("classId") Long classId, @PathVariable("courseId") Long courseId){
        classCourseService.removeCourseFromClass(classId, courseId);
    }

    @GetMapping(path = "/{classId}/available-courses", produces = "application/json")
    @PreAuthorize("hasAuthority('coach')")
    public List<CourseSummaryResponseDto> getCoursesNotLinkedToClass(@PathVariable("classId") Long classId) {
        return classCourseService.getCoursesNotLinkedToClass(classId);
    }


}
