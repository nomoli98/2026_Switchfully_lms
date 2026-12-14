package com.application.lms.codelabProgress.domain;

import com.application.lms.classEnrollment.domain.ClassEnrollment;
import com.application.lms.codelab.domain.Codelab;
import com.application.lms.schoolClass.domain.SchoolClass;
import com.application.lms.user.domain.User;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.HashSet;

import static org.assertj.core.api.Assertions.assertThat;

class CodelabProgressTest {

    private static final LocalDateTime CREATED = LocalDateTime.of(2026, 12, 9, 10, 0);
    private static final LocalDateTime LATER = LocalDateTime.of(2026, 12, 10, 14, 30);

    private ClassEnrollment enrollment;
    private Codelab codelab;

    @BeforeEach
    void setUp() {
        User student = new User("kc-student", "anna@example.com", "Anna");
        SchoolClass schoolClass = new SchoolClass("Java", LocalDate.of(2027, 1, 1), LocalDate.of(2027, 6, 1), new HashSet<>());
        enrollment = new ClassEnrollment(student, schoolClass, LocalDate.of(2026, 12, 9), null);
        codelab = new Codelab("Hello world", null, 1L);
    }

    @Test
    void constructor_keepsAllValues() {
        CodelabProgress progress = new CodelabProgress(enrollment, codelab, CodelabProgressStatusEnum.NOT_STARTED, CREATED);

        assertThat(progress.getId()).isNull();
        assertThat(progress.getClassEnrollment()).isSameAs(enrollment);
        assertThat(progress.getCodelab()).isSameAs(codelab);
        assertThat(progress.getStatus()).isEqualTo(CodelabProgressStatusEnum.NOT_STARTED);
        assertThat(progress.getUpdatedAt()).isEqualTo(CREATED);
    }

    @Test
    void changeStatus_updatesTheStatusAndTheTimestamp() {
        CodelabProgress progress = new CodelabProgress(enrollment, codelab, CodelabProgressStatusEnum.NOT_STARTED, CREATED);

        progress.changeStatus(CodelabProgressStatusEnum.BUSY, LATER);

        assertThat(progress.getStatus()).isEqualTo(CodelabProgressStatusEnum.BUSY);
        assertThat(progress.getUpdatedAt()).isEqualTo(LATER);
    }

    @Test
    void changeStatus_doesNotTouchTheEnrollmentOrTheCodelab() {
        CodelabProgress progress = new CodelabProgress(enrollment, codelab, CodelabProgressStatusEnum.NOT_STARTED, CREATED);

        progress.changeStatus(CodelabProgressStatusEnum.DONE, LATER);

        assertThat(progress.getClassEnrollment()).isSameAs(enrollment);
        assertThat(progress.getCodelab()).isSameAs(codelab);
    }

    @ParameterizedTest
    @EnumSource(CodelabProgressStatusEnum.class)
    void changeStatus_acceptsEveryStatus(CodelabProgressStatusEnum status) {
        CodelabProgress progress = new CodelabProgress(enrollment, codelab, CodelabProgressStatusEnum.NOT_STARTED, CREATED);

        progress.changeStatus(status, LATER);

        assertThat(progress.getStatus()).isEqualTo(status);
    }

    @Test
    void changeStatus_toTheSameStatus_stillMovesTheTimestamp() {
        CodelabProgress progress = new CodelabProgress(enrollment, codelab, CodelabProgressStatusEnum.BUSY, CREATED);

        progress.changeStatus(CodelabProgressStatusEnum.BUSY, LATER);

        assertThat(progress.getUpdatedAt()).isEqualTo(LATER);
    }

    @Test
    void belongsTo_theStudentOfTheEnrollment_isTrue() {
        CodelabProgress progress = new CodelabProgress(enrollment, codelab, CodelabProgressStatusEnum.BUSY, CREATED);

        assertThat(progress.belongsTo("kc-student")).isTrue();
    }

    @Test
    void belongsTo_anotherStudent_isFalse() {
        CodelabProgress progress = new CodelabProgress(enrollment, codelab, CodelabProgressStatusEnum.BUSY, CREATED);

        assertThat(progress.belongsTo("kc-someone-else")).isFalse();
    }

    @Test
    void belongsTo_null_isFalse() {
        CodelabProgress progress = new CodelabProgress(enrollment, codelab, CodelabProgressStatusEnum.BUSY, CREATED);

        assertThat(progress.belongsTo(null)).isFalse();
    }
}
