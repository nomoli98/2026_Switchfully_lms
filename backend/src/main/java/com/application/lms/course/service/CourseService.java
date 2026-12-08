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
import com.application.lms.schoolClassCourse.repository.SchoolClassCourseRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;

@Transactional
@Service
public class CourseService {
    private final CourseRepository courseRepository;
    private final CourseModuleRepository courseModuleRepository;
    private final SchoolClassCourseRepository schoolClassCourseRepository;
    private final CourseMapper courseMapper;

    public CourseService(CourseRepository courseRepository,
                         CourseModuleRepository courseModuleRepository,
                         SchoolClassCourseRepository schoolClassCourseRepository,
                         CourseMapper courseMapper) {
        this.courseRepository = courseRepository;
        this.courseModuleRepository = courseModuleRepository;
        this.schoolClassCourseRepository = schoolClassCourseRepository;
        this.courseMapper = courseMapper;
    }

    @Transactional(readOnly = true)
    public List<CourseSummaryResponseDto> getAllCoursesByClass(Long classId) {
        List<Course> courses = schoolClassCourseRepository.getAllByClassesId(classId);
        List<CourseSummaryResponseDto> responseCourses = new ArrayList<>();
        for (Course course : courses) {
            Long moduleCount = courseModuleRepository.countByCourse_Id(course.getId());
            responseCourses.add(new CourseSummaryResponseDto(
                    course.getId(),
                    course.getName(),
                    moduleCount
            ));
        }
        return responseCourses;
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
