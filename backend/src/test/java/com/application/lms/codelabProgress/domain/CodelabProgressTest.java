package com.application.lms.codelabProgress.domain;

import com.application.lms.classEnrollment.domain.ClassEnrollment;
import com.application.lms.codelab.domain.Codelab;
import com.application.lms.schoolClass.domain.SchoolClass;
import com.application.lms.user.domain.User;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;

class CodelabProgressTest {

    private static final LocalDateTime UPDATED = LocalDateTime.of(2026, 12, 3, 10, 0);

    private final Codelab codelab = new Codelab("Hello world", null, 1L);
    private final ClassEnrollment enrollment = new ClassEnrollment(
            new User(1L, "kc-student", "student@example.com", "Student"),
            new SchoolClass("Java 2026", LocalDate.of(2026, 9, 1), LocalDate.of(2027, 1, 31), Set.of()),
            LocalDate.of(2026, 9, 1),
            null);

    private final CodelabProgress progress = new CodelabProgress(3L, enrollment, codelab, "DONE", UPDATED);

    @Test
    void getId() {
        assertThat(progress.getId()).isEqualTo(3L);
    }

    @Test
    void getClassEnrollment() {
        assertThat(progress.getClassEnrollment()).isSameAs(enrollment);
    }

    @Test
    void getCodelab() {
        assertThat(progress.getCodelab()).isSameAs(codelab);
    }

    @Test
    void getStatus() {
        assertThat(progress.getStatus()).isEqualTo("DONE");
    }

    @Test
    void getUpdatedAt() {
        assertThat(progress.getUpdatedAt()).isEqualTo(UPDATED);
    }
}