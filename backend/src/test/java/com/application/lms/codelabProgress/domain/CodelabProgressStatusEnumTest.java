package com.application.lms.codelabProgress.domain;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.util.Arrays;

import static org.assertj.core.api.Assertions.assertThat;

class CodelabProgressStatusEnumTest {

    @ParameterizedTest
    @CsvSource({
            "NOT_STARTED, not started",
            "BUSY, busy",
            "TESTING, testing",
            "REFACTORING, refactoring",
            "STUCK, stuck",
            "FEEDBACK_NEEDED, feedback needed",
            "DONE, done"
    })
    void getLabel_returnsTheReadableName(CodelabProgressStatusEnum status, String label) {
        assertThat(status.getLabel()).isEqualTo(label);
    }

    @Test
    void names_matchTheValuesAllowedByTheDatabase() {
        // codelab_progress_status_check in V2__add_courses_codelabs_and_progress.sql only accepts these
        // values. If a status is added or renamed here, the migration must change too.
        assertThat(Arrays.stream(CodelabProgressStatusEnum.values()).map(Enum::name))
                .containsExactlyInAnyOrder("NOT_STARTED", "BUSY", "FEEDBACK_NEEDED", "STUCK", "TESTING", "REFACTORING", "DONE");
    }

    @Test
    void names_fitInTheStatusColumn() {
        // the STATUS column is VARCHAR(20)
        assertThat(CodelabProgressStatusEnum.values())
                .allSatisfy(status -> assertThat(status.name().length()).isLessThanOrEqualTo(20));
    }
}
