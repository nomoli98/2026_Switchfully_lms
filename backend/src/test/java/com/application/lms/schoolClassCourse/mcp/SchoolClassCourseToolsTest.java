package com.application.lms.schoolClassCourse.mcp;

import com.application.lms.course.dtos.CourseSummaryResponseDto;
import com.application.lms.schoolClassCourse.service.SchoolClassCourseService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class SchoolClassCourseToolsTest {

    @Mock
    private SchoolClassCourseService classCourseService;

    @InjectMocks
    private SchoolClassCourseTools tools;

    @Test
    void listCoursesOfClass_delegates() {
        List<CourseSummaryResponseDto> courses = List.of(new CourseSummaryResponseDto(1L, "Java", 3L));
        when(classCourseService.getAllCoursesByClass(4L)).thenReturn(courses);

        assertThat(tools.listCoursesOfClass(4L)).isEqualTo(courses);
    }

    @Test
    void listCoursesNotInClass_delegates() {
        List<CourseSummaryResponseDto> courses = List.of(new CourseSummaryResponseDto(2L, "Python", 0L));
        when(classCourseService.getCoursesNotLinkedToClass(4L)).thenReturn(courses);

        assertThat(tools.listCoursesNotInClass(4L)).isEqualTo(courses);
    }

    @Test
    void addCoursesToClass_delegatesWithIdsInOrderAndConfirms() {
        String result = tools.addCoursesToClass(4L, List.of(2L, 1L));

        verify(classCourseService).addCoursesToClass(4L, List.of(2L, 1L));
        assertThat(result).contains("[2, 1]").contains("class 4");
    }

    @Test
    void removeCourseFromClass_delegatesAndConfirms() {
        String result = tools.removeCourseFromClass(4L, 2L);

        verify(classCourseService).removeCourseFromClass(4L, 2L);
        assertThat(result).contains("Course 2").contains("class 4");
    }
}