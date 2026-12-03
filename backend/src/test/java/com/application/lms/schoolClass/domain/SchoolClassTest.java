package com.application.lms.schoolClass.domain;

import com.application.lms.course.domain.Course;
import com.application.lms.user.domain.User;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;

class SchoolClassTest {

    private final User coach = new User(1L, "kc-coach", "coach@example.com", "Coach");
    private final Course java = new Course(10L, "Java");
    private final SchoolClass schoolClass = new SchoolClass("Java Fall 2026",
                                                            LocalDate.of(2026, 9, 1),
                                                            LocalDate.of(2027, 1, 31),
                                                            Set.of(coach),
                                                            Set.of(java));

    @Test
    void getId_beforeSaving_isNull() {
        assertThat(schoolClass.getId()).isNull();
    }

    @Test
    void getName() {
        assertThat(schoolClass.getName()).isEqualTo("Java Fall 2026");
    }

    @Test
    void getStartDate() {
        assertThat(schoolClass.getStartDate()).isEqualTo(LocalDate.of(2026, 9, 1));
    }

    @Test
    void getEndDate() {
        assertThat(schoolClass.getEndDate()).isEqualTo(LocalDate.of(2027, 1, 31));
    }

    @Test
    void getCoaches() {
        assertThat(schoolClass.getCoaches()).containsExactly(coach);
    }

    @Test
    void getClassCourses() {
        assertThat(schoolClass.getClassCourses()).containsExactly(java);
    }

    @Test
    void noArgConstructor_forJpa_leavesEverythingEmpty() {
        SchoolClass empty = new SchoolClass();

        assertThat(empty.getId()).isNull();
        assertThat(empty.getName()).isNull();
        assertThat(empty.getCoaches()).isNull();
        assertThat(empty.getClassCourses()).isNull();
    }
}
