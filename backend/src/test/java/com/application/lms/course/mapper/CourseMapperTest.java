package com.application.lms.course.mapper;

import com.application.lms.course.domain.Course;
import com.application.lms.course.dtos.CourseRequestDto;
import com.application.lms.course.dtos.CourseResponseDto;
import com.application.lms.course.dtos.CourseSummaryResponseDto;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

import static org.assertj.core.api.Assertions.assertThat;

class CourseMapperTest {

    private final CourseMapper courseMapper = new CourseMapper();

    @Test
    void toDto_copiesIdAndName() {
        Course course = courseWithId(7L, "Java");

        CourseResponseDto dto = courseMapper.toDto(course);

        assertThat(dto).isEqualTo(new CourseResponseDto(7L, "Java"));
    }

    @Test
    void toDto_unsavedCourse_hasNullId() {
        CourseResponseDto dto = courseMapper.toDto(new Course("Java"));

        assertThat(dto.id()).isNull();
        assertThat(dto.name()).isEqualTo("Java");
    }

    @Test
    void toSummaryDto_copiesIdNameAndModuleCount() {
        Course course = courseWithId(3L, "Angular");

        CourseSummaryResponseDto dto = courseMapper.toSummaryDto(course, 5L);

        assertThat(dto).isEqualTo(new CourseSummaryResponseDto(3L, "Angular", 5L));
    }

    @Test
    void toSummaryDto_withZeroModules_keepsZero() {
        CourseSummaryResponseDto dto = courseMapper.toSummaryDto(courseWithId(3L, "SQL"), 0L);

        assertThat(dto.moduleCount()).isZero();
    }

    @Test
    void toDomain_createsCourseWithNameAndNoId() {
        Course course = courseMapper.toDomain(new CourseRequestDto("Spring Boot", null));

        assertThat(course.getName()).isEqualTo("Spring Boot");
        assertThat(course.getId()).isNull();
    }

    private Course courseWithId(Long id, String name) {
        Course course = new Course(name);
        ReflectionTestUtils.setField(course, "id", id);
        return course;
    }
}