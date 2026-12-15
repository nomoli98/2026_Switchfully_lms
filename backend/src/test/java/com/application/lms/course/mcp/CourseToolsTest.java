package com.application.lms.course.mcp;

import com.application.lms.course.dtos.CourseRequestDto;
import com.application.lms.course.dtos.CourseResponseDto;
import com.application.lms.course.dtos.CourseSummaryResponseDto;
import com.application.lms.course.dtos.UpdateCourseNameRequestDto;
import com.application.lms.course.service.CourseService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class CourseToolsTest {

    @Mock
    private CourseService courseService;

    @InjectMocks
    private CourseTools tools;

    @Test
    void listCourses_delegates() {
        List<CourseSummaryResponseDto> courses = List.of(new CourseSummaryResponseDto(1L, "Java", 3L));
        when(courseService.getAllCourses()).thenReturn(courses);

        assertThat(tools.listCourses()).isEqualTo(courses);
    }

    @Test
    void getCourse_delegates() {
        CourseResponseDto course = new CourseResponseDto(1L, "Java");
        when(courseService.getCourseById(1L)).thenReturn(course);

        assertThat(tools.getCourse(1L)).isEqualTo(course);
    }

    @Test
    void createCourse_withoutClass_buildsRequestDto() {
        CourseResponseDto course = new CourseResponseDto(1L, "Java 2026");
        when(courseService.createCourse(new CourseRequestDto("Java 2026", null))).thenReturn(course);

        assertThat(tools.createCourse("Java 2026", null)).isEqualTo(course);
    }

    @Test
    void createCourse_withClass_passesClassId() {
        CourseResponseDto course = new CourseResponseDto(1L, "Java 2026");
        when(courseService.createCourse(new CourseRequestDto("Java 2026", 4L))).thenReturn(course);

        assertThat(tools.createCourse("Java 2026", 4L)).isEqualTo(course);
    }

    @Test
    void renameCourse_buildsUpdateDto() {
        CourseResponseDto course = new CourseResponseDto(1L, "Java advanced");
        when(courseService.updateCourse(1L, new UpdateCourseNameRequestDto("Java advanced"))).thenReturn(course);

        assertThat(tools.renameCourse(1L, "Java advanced")).isEqualTo(course);
    }
}