package com.application.lms.course.domain;

import org.junit.jupiter.api.Test;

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
}