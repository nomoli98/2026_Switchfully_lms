package com.application.lms.codelabProgress.utils;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import static org.assertj.core.api.Assertions.assertThat;

class AveragesCodelabsProgressTest {

    @ParameterizedTest(name = "{0} of {1} done = {2}%")
    @CsvSource({
            "0, 4, 0",
            "1, 4, 25",
            "3, 4, 75",
            "4, 4, 100",
            "1, 3, 33",
            "2, 3, 67",
            "1, 8, 13",
            "1, 200, 1",
            "1, 201, 0"
    })
    void toPercentage_roundsToTheNearestWholePercentage(long done, long total, int expected) {
        assertThat(AveragesCodelabsProgress.toPercentage(done, total)).isEqualTo(expected);
    }

    @Test
    void toPercentage_nothingToDo_is0InsteadOfDividingByZero() {
        assertThat(AveragesCodelabsProgress.toPercentage(0, 0)).isZero();
    }

    @Test
    void toPercentage_worksWithLargeNumbers() {
        assertThat(AveragesCodelabsProgress.toPercentage(3_000_000_000L, 4_000_000_000L)).isEqualTo(75);
    }
}
