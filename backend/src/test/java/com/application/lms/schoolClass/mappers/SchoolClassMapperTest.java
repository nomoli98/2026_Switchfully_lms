package com.application.lms.schoolClass.mappers;

import com.application.lms.schoolClass.domain.SchoolClass;
import com.application.lms.schoolClass.domain.Status;
import com.application.lms.schoolClass.dtos.SchoolClassOverviewResponseDto;
import com.application.lms.schoolClass.dtos.SchoolClassRequestDto;
import com.application.lms.schoolClass.dtos.SchoolClassResponseDto;
import com.application.lms.schoolClass.dtos.SchoolClassSummaryResponseDto;
import com.application.lms.user.domain.User;
import com.application.lms.user.dtos.UserResponseDto;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.springframework.test.util.ReflectionTestUtils;

import java.time.LocalDate;
import java.util.List;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;

class SchoolClassMapperTest {

    private final SchoolClassMapper mapper = new SchoolClassMapper();

    @Test
    void toSummaryDto_copiesClassFieldsAndGivenCounts() {
        SchoolClass schoolClass = new SchoolClass("Java Fall 2026",
                                                  LocalDate.of(2026, 9, 1), LocalDate.of(2027, 1, 31), Set.of());
        ReflectionTestUtils.setField(schoolClass, "id", 42L);

        SchoolClassSummaryResponseDto dto = mapper.toSummaryDto(schoolClass, 15L, 4L, 2, Status.ACTIVE);
        assertThat(dto.id()).isEqualTo(42L);
        assertThat(dto.name()).isEqualTo("Java Fall 2026");
        assertThat(dto.startDate()).isEqualTo(LocalDate.of(2026, 9, 1));
        assertThat(dto.endDate()).isEqualTo(LocalDate.of(2027, 1, 31));
        assertThat(dto.studentCount()).isEqualTo(15L);
        assertThat(dto.courseCount()).isEqualTo(4L);
        assertThat(dto.courseCount()).isEqualTo(4L);        assertThat(dto.status()).isEqualTo(Status.ACTIVE);
    }

    @Test
    void toSummaryDto_usesTheGivenCountsRatherThanTheClassCollections() {
        SchoolClass schoolClass = new SchoolClass("Class", LocalDate.of(2025, 1, 1), LocalDate.of(2025, 6, 30),
                                                  Set.of());

        SchoolClassSummaryResponseDto dto = mapper.toSummaryDto(schoolClass, 0L, 7L, 3, Status.PAST);
        assertThat(dto.courseCount()).isEqualTo(7L);        assertThat(dto.coachCount()).isEqualTo(3L);
        assertThat(dto.studentCount()).isZero();
        assertThat(dto.status()).isEqualTo(Status.PAST);
    }

    @ParameterizedTest
    @EnumSource(Status.class)
    void toSummaryDto_copiesTheGivenStatus(Status status) {
        SchoolClass schoolClass = new SchoolClass("Class", LocalDate.of(2026, 1, 1), LocalDate.of(2026, 6, 30),
                                                  Set.of());

        SchoolClassSummaryResponseDto dto = mapper.toSummaryDto(schoolClass, 0L, 0L, 0, status);
        assertThat(dto.status()).isEqualTo(status);
    }

    @Test
    void toDto_copiesClassFieldsAndCoaches() {
        User coach = new User(1L, "kc-coach", "coach@example.com", "Coach");
        SchoolClass schoolClass = new SchoolClass("Java Fall 2026",
                                                  LocalDate.of(2026, 9, 1), LocalDate.of(2027, 1, 31), Set.of(coach));
        ReflectionTestUtils.setField(schoolClass, "id", 42L);

        SchoolClassResponseDto dto = mapper.toDto(schoolClass);

        assertThat(dto).isEqualTo(new SchoolClassResponseDto(42L, "Java Fall 2026",
                                                             LocalDate.of(2026, 9, 1), LocalDate.of(2027, 1, 31),
                                                             Set.of(new UserResponseDto(1L, "coach@example.com", "Coach"))));
    }

    @Test
    void toDomain_copiesRequestFieldsAndGivenCoaches() {
        User coach = new User(1L, "kc-coach", "coach@example.com", "Coach");
        SchoolClassRequestDto request = new SchoolClassRequestDto("Java Bootcamp 2027",
                                                                  LocalDate.of(2027, 1, 4), LocalDate.of(2027, 6, 30));

        SchoolClass schoolClass = mapper.toDomain(request, Set.of(coach));

        assertThat(schoolClass.getId()).isNull();
        assertThat(schoolClass.getName()).isEqualTo("Java Bootcamp 2027");
        assertThat(schoolClass.getStartDate()).isEqualTo(LocalDate.of(2027, 1, 4));
        assertThat(schoolClass.getEndDate()).isEqualTo(LocalDate.of(2027, 6, 30));
        assertThat(schoolClass.getCoaches()).containsExactly(coach);
    }

    @Test
    void toOverviewDto_copiesClassFieldsCoachesAndGivenStudents() {
        User coach = new User(1L, "kc-coach", "coach@example.com", "Coach");
        User anna = new User(2L, "kc-anna", "anna@example.com", "Anna");
        User bob = new User(3L, "kc-bob", "bob@example.com", "Bob");
        SchoolClass schoolClass = new SchoolClass("Java Fall 2026",
                                                  LocalDate.of(2026, 9, 1), LocalDate.of(2027, 1, 31), Set.of(coach));
        ReflectionTestUtils.setField(schoolClass, "id", 42L);

        SchoolClassOverviewResponseDto dto = mapper.toOverviewDto(schoolClass, List.of(anna, bob));

        assertThat(dto).isEqualTo(new SchoolClassOverviewResponseDto(
                42L, "Java Fall 2026",
                LocalDate.of(2026, 9, 1), LocalDate.of(2027, 1, 31),
                Set.of(new UserResponseDto(1L, "coach@example.com", "Coach")),
                Set.of(new UserResponseDto(2L, "anna@example.com", "Anna"),
                       new UserResponseDto(3L, "bob@example.com", "Bob"))));
    }

    @Test
    void toOverviewDto_withoutStudents_returnsEmptyStudentSet() {
        User coach = new User(1L, "kc-coach", "coach@example.com", "Coach");
        SchoolClass schoolClass = new SchoolClass("Empty class",
                                                  LocalDate.of(2026, 9, 1), LocalDate.of(2027, 1, 31), Set.of(coach));

        SchoolClassOverviewResponseDto dto = mapper.toOverviewDto(schoolClass, List.of());

        assertThat(dto.students()).isEmpty();
        assertThat(dto.coaches()).containsExactly(new UserResponseDto(1L, "coach@example.com", "Coach"));
    }
}