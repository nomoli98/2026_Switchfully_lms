package com.application.lms.course.mapper;

import com.application.lms.course.domain.Course;
import com.application.lms.course.dtos.CourseRequestDto;
import com.application.lms.course.dtos.CourseResponseDto;
import com.application.lms.course.dtos.CourseSummaryResponseDto;
import org.springframework.stereotype.Component;

@Component
public class CourseMapper {

    public CourseResponseDto toDto(Course course) {
        return new CourseResponseDto(
                course.getId(),
                course.getName()
        );
    }

    public CourseSummaryResponseDto toSummaryDto(Course course, Long moduleCount) {

        return new CourseSummaryResponseDto(
                course.getId(),
                course.getName(),
                moduleCount
        );
    }

    public Course toDomain(CourseRequestDto requestDto) {
        return new Course(
                requestDto.name()
        );
    }
}
