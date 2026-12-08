package com.application.lms.course.service;

import com.application.lms.course.domain.Course;
import com.application.lms.course.dtos.CourseRequestDto;
import com.application.lms.course.dtos.CourseResponseDto;
import com.application.lms.course.dtos.UpdateCourseNameRequestDto;
import com.application.lms.course.mapper.CourseMapper;
import com.application.lms.course.repository.CourseRepository;
import com.application.lms.exception.notFound.CourseNotFoundException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Transactional
@Service
public class CourseService {
    private final CourseRepository courseRepository;
    private final CourseMapper courseMapper;

    public CourseService(CourseRepository courseRepository,
                         CourseMapper courseMapper) {
        this.courseRepository = courseRepository;
        this.courseMapper = courseMapper;
    }

    public CourseResponseDto createCourse(CourseRequestDto requestDto) {
        Course newCourse = courseMapper.toDomain(requestDto);
        return courseMapper.toDto(courseRepository.save(newCourse));
    }

    @Transactional(readOnly = true)
    public CourseResponseDto getCourseById(Long courseId) {
        Course course = findById(courseId);
        return courseMapper.toDto(course);
    }

    public CourseResponseDto updateCourse(Long courseId, UpdateCourseNameRequestDto updateDto) {
        Course course = findById(courseId);
        course.changeName(updateDto.name().trim());
        return courseMapper.toDto(course);
    }

    private Course findById(Long courseId) {
        return courseRepository.findById(courseId)
                               .orElseThrow(() -> new CourseNotFoundException(courseId));
    }

}
