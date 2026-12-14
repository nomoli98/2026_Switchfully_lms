package com.application.lms.user.domain;

import com.application.lms.schoolClass.domain.SchoolClass;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;

class UserTest {

    private final SchoolClass javaClass = new SchoolClass("Java 2026",
                                                          LocalDate.of(2026, 9, 1),
                                                          LocalDate.of(2027, 1, 31),
                                                          Set.of());

    @Test
    void constructorWithIdAndCoachedClasses_setsEveryField() {
        User coach = new User(1L, "kc-coach", "coach@example.com", "Coach", Set.of(javaClass));

        assertThat(coach.getId()).isEqualTo(1L);
        assertThat(coach.getKeycloakId()).isEqualTo("kc-coach");
        assertThat(coach.getEmail()).isEqualTo("coach@example.com");
        assertThat(coach.getDisplayName()).isEqualTo("Coach");
        assertThat(coach.getClassesCoached()).containsExactly(javaClass);
    }

    @Test
    void constructorWithCoachedClassesButNoId_leavesTheIdEmpty() {
        User coach = new User("kc-coach", "coach@example.com", "Coach", Set.of(javaClass));

        assertThat(coach.getId()).isNull();
        assertThat(coach.getKeycloakId()).isEqualTo("kc-coach");
        assertThat(coach.getEmail()).isEqualTo("coach@example.com");
        assertThat(coach.getDisplayName()).isEqualTo("Coach");
        assertThat(coach.getClassesCoached()).containsExactly(javaClass);
    }

    @Test
    void constructorWithoutCoachedClasses_hasNoCoachedClasses() {
        User student = new User("kc-student", "student@example.com", "Student");

        assertThat(student.getId()).isNull();
        assertThat(student.getClassesCoached()).isNullOrEmpty();
    }

    @Test
    void changeDisplayName_replacesTheDisplayName() {
        User user = new User(1L, "kc-user", "user@example.com", "Old");

        user.changeDisplayName("New");

        assertThat(user.getDisplayName()).isEqualTo("New");
    }

    @Test
    void changeEmail_replacesTheEmail() {
        User user = new User(1L, "kc-user", "old@example.com", "User");

        user.changeEmail("new@example.com");

        assertThat(user.getEmail()).isEqualTo("new@example.com");
    }
}