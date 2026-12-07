package com.application.lms.course.domain;

import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

import static org.assertj.core.api.Assertions.assertThat;

class CourseTest {

    @Test
    void constructor_setsName() {
        Course course = new Course("Java");

        assertThat(course.getName()).isEqualTo("Java");
    }

    @Test
    void newCourse_hasNoIdUntilPersisted() {
        Course course = new Course("Java");

        assertThat(course.getId()).isNull();
    }

    @Test
    void newCourse_isNotLinkedToAnyClass() {
        Course course = new Course("Java");

        assertThat(course.getClasses()).isNullOrEmpty();
    }

    @Test
    void changeName_replacesTheName() {
        Course course = new Course("Java");

        course.changeName("Java Advanced");

        assertThat(course.getName()).isEqualTo("Java Advanced");
    }

    @Test
    void changeName_keepsTheSameId() {
        Course course = new Course("Java");
        ReflectionTestUtils.setField(course, "id", 7L);

        course.changeName("Java Advanced");

        assertThat(course.getId()).isEqualTo(7L);
    }
}