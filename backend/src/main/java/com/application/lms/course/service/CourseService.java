package com.application.lms.course.service;

import com.application.lms.course.domain.Course;
import com.application.lms.course.dtos.CourseRequestDto;
import com.application.lms.course.dtos.CourseResponseDto;
import com.application.lms.course.dtos.CourseSummaryResponseDto;
import com.application.lms.course.dtos.UpdateCourseNameRequestDto;
import com.application.lms.course.mapper.CourseMapper;
import com.application.lms.course.repository.CourseRepository;
import com.application.lms.courseModule.repository.CourseModuleRepository;
import com.application.lms.exception.notFound.CourseNotFoundException;
import com.application.lms.schoolClassCourse.service.SchoolClassCourseService;
import jakarta.validation.Valid;
import org.springframework.data.domain.Sort;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.validation.annotation.Validated;

import java.util.List;

@Transactional
@Service
@Validated
public class CourseService {
    private final CourseRepository courseRepository;
    private final CourseModuleRepository courseModuleRepository;
    private final CourseMapper courseMapper;
    private final SchoolClassCourseService schoolClassCourseService;

    public CourseService(CourseRepository courseRepository, CourseModuleRepository courseModuleRepository,
                         CourseMapper courseMapper,
                         SchoolClassCourseService schoolClassCourseService) {
        this.courseRepository = courseRepository;
        this.courseModuleRepository = courseModuleRepository;
        this.courseMapper = courseMapper;
        this.schoolClassCourseService = schoolClassCourseService;
    }

    @PreAuthorize("hasAuthority('coach')")
    public CourseResponseDto createCourse(@Valid CourseRequestDto requestDto) {
        Course savedCourse = courseRepository.save(courseMapper.toDomain(requestDto));
        if (requestDto.classId() != null) {
            schoolClassCourseService.addCourseToClass(requestDto.classId(), savedCourse.getId());
        }
        return courseMapper.toDto(savedCourse);
    }

    @Transactional(readOnly = true)
    @PreAuthorize("hasAnyAuthority('coach', 'student')")
    public CourseResponseDto getCourseById(Long courseId) {
        Course course = findById(courseId);
        return courseMapper.toDto(course);
    }

    @PreAuthorize("hasAuthority('coach')")
    public CourseResponseDto updateCourse(Long courseId, @Valid UpdateCourseNameRequestDto updateDto) {
        Course course = findById(courseId);
        course.changeName(updateDto.name().trim());
        return courseMapper.toDto(course);
    }

    private Course findById(Long courseId) {
        return courseRepository.findById(courseId)
                               .orElseThrow(() -> new CourseNotFoundException(courseId));
    }

    @Transactional(readOnly = true)
    @PreAuthorize("hasAuthority('coach')")
    public List<CourseSummaryResponseDto> getAllCourses() {
        return courseRepository.findAll(Sort.by("name"))
                               .stream()
                               .map(course -> new CourseSummaryResponseDto(
                                       course.getId(),
                                       course.getName(),
                                       courseModuleRepository.countByCourse_Id(course.getId())))
                               .toList();
    }

}