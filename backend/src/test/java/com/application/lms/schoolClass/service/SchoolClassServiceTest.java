package com.application.lms.schoolClass.service;

import com.application.lms.classEnrollment.repository.ClassEnrollmentRepository;
import com.application.lms.course.domain.Course;
import com.application.lms.exception.CoachNotFoundException;
import com.application.lms.exception.NotFoundException;
import com.application.lms.schoolClass.domain.SchoolClass;
import com.application.lms.schoolClass.dtos.SchoolClassSummaryResponseDto;
import com.application.lms.schoolClass.mappers.SchoolClassMapper;
import com.application.lms.schoolClass.repository.SchoolClassRepository;
import com.application.lms.user.domain.User;
import com.application.lms.user.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class SchoolClassServiceTest {

    private static final LocalDate TODAY = LocalDate.of(2026, 12, 3);
    private static final Clock FIXED_CLOCK = Clock.fixed(Instant.parse("2026-12-03T10:00:00Z"), ZoneOffset.UTC);
    private static final String COACH_KEYCLOAK_ID = "kc-coach";

    @Mock
    private SchoolClassRepository schoolClassRepository;

    @Mock
    private UserRepository userRepository;

    @Mock
    private ClassEnrollmentRepository classEnrollmentRepository;

    private SchoolClassService schoolClassService;

    private final User coach = new User(1L, COACH_KEYCLOAK_ID, "coach@example.com", "Coach");
    private final User otherCoach = new User(2L, "kc-other", "other@example.com", "Other Coach");
    private final Course java = new Course(10L, "Java");
    private final Course angular = new Course(11L, "Angular");
    private final Course sql = new Course(12L, "SQL");

    @BeforeEach
    void setUp() {
        schoolClassService = new SchoolClassService(schoolClassRepository, userRepository,
                classEnrollmentRepository, new SchoolClassMapper(), FIXED_CLOCK);
    }

    @Test
    void getAllClassesByCoach_whenCoachUnknown_throwsCoachNotFoundAndDoesNotLookUpClassesOrStudents() {
        when(userRepository.findByKeycloakId("kc-ghost")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> schoolClassService.getAllClassesByCoach("kc-ghost"))
                .isInstanceOf(CoachNotFoundException.class)
                .isInstanceOf(NotFoundException.class)
                .hasMessage("No coach was found for id: kc-ghost");

        verifyNoInteractions(schoolClassRepository, classEnrollmentRepository);
    }

    @Test
    void getAllClassesByCoach_whenCoachHasNoClasses_returnsEmptyList() {
        givenKnownCoach();
        when(schoolClassRepository.findAllByCoachesKeycloakId(COACH_KEYCLOAK_ID)).thenReturn(List.of());

        List<SchoolClassSummaryResponseDto> result = schoolClassService.getAllClassesByCoach(COACH_KEYCLOAK_ID);

        assertThat(result).isEmpty();
        verifyNoInteractions(classEnrollmentRepository);
    }

    @Test
    void getAllClassesByCoach_looksUpClassesWithTheGivenKeycloakId() {
        givenKnownCoach();
        when(schoolClassRepository.findAllByCoachesKeycloakId(anyString())).thenReturn(List.of());

        schoolClassService.getAllClassesByCoach(COACH_KEYCLOAK_ID);

        verify(userRepository).findByKeycloakId(COACH_KEYCLOAK_ID);
        verify(schoolClassRepository).findAllByCoachesKeycloakId(COACH_KEYCLOAK_ID);
    }

    @Test
    void getAllClassesByCoach_mapsEveryFieldOfTheClass() {
        givenKnownCoach();
        SchoolClass schoolClass = schoolClass(5L, "Java Fall 2026",
                LocalDate.of(2026, 9, 1), LocalDate.of(2027, 1, 31),
                Set.of(coach, otherCoach), Set.of(java, angular, sql));
        when(schoolClassRepository.findAllByCoachesKeycloakId(COACH_KEYCLOAK_ID)).thenReturn(List.of(schoolClass));
        when(classEnrollmentRepository.countBySchoolClass_IdAndLeftAtIsNull(5L)).thenReturn(12L);

        List<SchoolClassSummaryResponseDto> result = schoolClassService.getAllClassesByCoach(COACH_KEYCLOAK_ID);

        assertThat(result).containsExactly(new SchoolClassSummaryResponseDto(
                5L, "Java Fall 2026", LocalDate.of(2026, 9, 1), LocalDate.of(2027, 1, 31),
                12L, 3, 2, true));
    }

    @Test
    void getAllClassesByCoach_whenClassHasNoStudentsOrCourses_returnsZeroCounts() {
        givenKnownCoach();
        SchoolClass emptyClass = schoolClass(7L, "Empty", TODAY, TODAY.plusMonths(3), Set.of(coach), Set.of());
        when(schoolClassRepository.findAllByCoachesKeycloakId(COACH_KEYCLOAK_ID)).thenReturn(List.of(emptyClass));
        when(classEnrollmentRepository.countBySchoolClass_IdAndLeftAtIsNull(7L)).thenReturn(0L);

        SchoolClassSummaryResponseDto result = schoolClassService.getAllClassesByCoach(COACH_KEYCLOAK_ID).getFirst();

        assertThat(result.studentCount()).isZero();
        assertThat(result.courseCount()).isZero();
        assertThat(result.coachCount()).isEqualTo(1);
    }

    @ParameterizedTest(name = "end date {0} day(s) from today -> active = {1}")
    @CsvSource({
            "-365, false",
            "-1,   false",
            "0,    true",
            "1,    true",
            "365,  true"
    })
    void getAllClassesByCoach_activeDependsOnEndDateComparedToToday(long daysFromToday, boolean expectedActive) {
        givenKnownCoach();
        SchoolClass schoolClass = schoolClass(3L, "Class", TODAY.minusYears(2), TODAY.plusDays(daysFromToday),
                Set.of(coach), Set.of(java));
        when(schoolClassRepository.findAllByCoachesKeycloakId(COACH_KEYCLOAK_ID)).thenReturn(List.of(schoolClass));
        when(classEnrollmentRepository.countBySchoolClass_IdAndLeftAtIsNull(3L)).thenReturn(1L);

        SchoolClassSummaryResponseDto result = schoolClassService.getAllClassesByCoach(COACH_KEYCLOAK_ID).getFirst();

        assertThat(result.active()).isEqualTo(expectedActive);
    }

    private void givenKnownCoach() {
        when(userRepository.findByKeycloakId(COACH_KEYCLOAK_ID)).thenReturn(Optional.of(coach));
    }

    private static SchoolClass schoolClass(Long id, String name, LocalDate start, LocalDate end,
                                           Set<User> coaches, Set<Course> courses) {
        SchoolClass schoolClass = new SchoolClass(name, start, end, coaches, courses);
        ReflectionTestUtils.setField(schoolClass, "id", id);
        return schoolClass;
    }
}
