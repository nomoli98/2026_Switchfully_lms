package com.application.lms.course.service;

import com.application.lms.course.domain.Course;
import com.application.lms.course.dtos.CourseRequestDto;
import com.application.lms.course.dtos.CourseResponseDto;
import com.application.lms.course.dtos.CourseSummaryResponseDto;
import com.application.lms.course.mapper.CourseMapper;
import com.application.lms.course.repository.CourseRepository;
import com.application.lms.courseModule.repository.CourseModuleRepository;
import jakarta.transaction.Transactional;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;

@Transactional
@Service
public class CourseService {
    private final CourseRepository courseRepository;
    private final CourseModuleRepository courseModuleRepository;
    private final CourseMapper courseMapper;

    public CourseService(CourseRepository courseRepository,
                         CourseModuleRepository courseModuleRepository, CourseMapper courseMapper) {
        this.courseRepository = courseRepository;
        this.courseModuleRepository = courseModuleRepository;
        this.courseMapper = courseMapper;
    }

    public List<CourseSummaryResponseDto> getAllCoursesByClass(Long classId) {
        List<Course> courses = courseRepository.getAllByClassesId(classId);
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
}
