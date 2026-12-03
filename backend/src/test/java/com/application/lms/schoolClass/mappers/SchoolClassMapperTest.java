package com.application.lms.schoolClass.mappers;

import com.application.lms.schoolClass.domain.SchoolClass;
import com.application.lms.schoolClass.dtos.SchoolClassSummaryResponseDto;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

import java.time.LocalDate;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;

class SchoolClassMapperTest {

    private final SchoolClassMapper mapper = new SchoolClassMapper();

    @Test
    void toDto_copiesClassFieldsAndGivenCounts() {
        SchoolClass schoolClass = new SchoolClass("Java Fall 2026",
                LocalDate.of(2026, 9, 1), LocalDate.of(2027, 1, 31), Set.of(), Set.of());
        ReflectionTestUtils.setField(schoolClass, "id", 42L);

        SchoolClassSummaryResponseDto dto = mapper.toSummaryDto(schoolClass, 15L, 4, 2, true);

        assertThat(dto.id()).isEqualTo(42L);
        assertThat(dto.name()).isEqualTo("Java Fall 2026");
        assertThat(dto.startDate()).isEqualTo(LocalDate.of(2026, 9, 1));
        assertThat(dto.endDate()).isEqualTo(LocalDate.of(2027, 1, 31));
        assertThat(dto.studentCount()).isEqualTo(15L);
        assertThat(dto.courseCount()).isEqualTo(4);
        assertThat(dto.coachCount()).isEqualTo(2);
        assertThat(dto.active()).isTrue();
    }

    @Test
    void toDto_usesTheGivenCountsRatherThanTheClassCollections() {
        SchoolClass schoolClass = new SchoolClass("Class", LocalDate.of(2025, 1, 1), LocalDate.of(2025, 6, 30),
                Set.of(), Set.of());

        SchoolClassSummaryResponseDto dto = mapper.toSummaryDto(schoolClass, 0L, 7, 3, false);

        assertThat(dto.courseCount()).isEqualTo(7);
        assertThat(dto.coachCount()).isEqualTo(3);
        assertThat(dto.studentCount()).isZero();
        assertThat(dto.active()).isFalse();
    }
}
