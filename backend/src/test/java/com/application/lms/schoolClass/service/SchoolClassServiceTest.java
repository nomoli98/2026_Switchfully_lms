package com.application.lms.schoolClass.service;

import com.application.lms.classEnrollment.domain.ClassEnrollment;
import com.application.lms.classEnrollment.repository.ClassEnrollmentRepository;
import com.application.lms.exception.notFound.ClassNotFoundException;
import com.application.lms.exception.notFound.CoachNotFoundException;
import com.application.lms.exception.notFound.NotFoundException;
import com.application.lms.schoolClass.domain.SchoolClass;
import com.application.lms.schoolClass.domain.Status;
import com.application.lms.schoolClass.dtos.SchoolClassOverviewResponseDto;
import com.application.lms.schoolClass.dtos.SchoolClassRequestDto;
import com.application.lms.schoolClass.dtos.SchoolClassResponseDto;
import com.application.lms.schoolClass.dtos.SchoolClassSummaryResponseDto;
import com.application.lms.schoolClass.dtos.UpdateClassNameRequestDto;
import com.application.lms.schoolClass.mappers.SchoolClassMapper;
import com.application.lms.schoolClass.repository.SchoolClassRepository;
import com.application.lms.schoolClassCourse.repository.SchoolClassCourseRepository;
import com.application.lms.user.domain.User;
import com.application.lms.user.dtos.UserResponseDto;
import com.application.lms.user.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Sort;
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
import static org.assertj.core.api.Assertions.tuple;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class SchoolClassServiceTest {

    private static final LocalDate TODAY = LocalDate.of(2026, 12, 3);
    private static final Clock FIXED_CLOCK = Clock.fixed(Instant.parse("2026-12-03T10:00:00Z"),
                                                         ZoneOffset.UTC);
    private static final String COACH_KEYCLOAK_ID = "kc-coach";
    private static final SchoolClassRequestDto CREATE_REQUEST = new SchoolClassRequestDto(
            "Java Bootcamp 2027", LocalDate.of(2027, 1, 4), LocalDate.of(2027, 6, 30));

    @Mock
    private SchoolClassRepository schoolClassRepository;

    @Mock
    private UserRepository userRepository;

    @Mock
    private ClassEnrollmentRepository classEnrollmentRepository;

    @Mock
    private SchoolClassCourseRepository schoolClassCourseRepository;

    private SchoolClassService schoolClassService;

    private final User coach = new User(1L, COACH_KEYCLOAK_ID, "coach@example.com", "Coach");
    private final User otherCoach = new User(2L, "kc-other", "other@example.com", "Other Coach");

    @BeforeEach
    void setUp() {
        schoolClassService = new SchoolClassService(schoolClassRepository,
                                                    userRepository,
                                                    classEnrollmentRepository,
                                                    schoolClassCourseRepository,
                                                    new SchoolClassMapper(),
                                                    FIXED_CLOCK);
    }

    @Test
    void getAllClassesByCoach_whenCoachUnknown_throwsCoachNotFoundAndDoesNotLookUpClassesOrStudents() {
        when(userRepository.findByKeycloakId("kc-ghost")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> schoolClassService.getAllClassesByCoach("kc-ghost"))
                .isInstanceOf(CoachNotFoundException.class)
                .isInstanceOf(NotFoundException.class)
                .hasMessage("No coach was found for id: kc-ghost");

        verifyNoInteractions(schoolClassRepository,
                             classEnrollmentRepository,
                             schoolClassCourseRepository);
    }

    @Test
    void getAllClassesByCoach_whenCoachHasNoClasses_returnsEmptyList() {
        givenKnownCoach();
        when(schoolClassRepository.findAllByCoachesKeycloakId(COACH_KEYCLOAK_ID)).thenReturn(List.of());

        List<SchoolClassSummaryResponseDto> result = schoolClassService.getAllClassesByCoach(
                COACH_KEYCLOAK_ID);

        assertThat(result).isEmpty();
        verifyNoInteractions(classEnrollmentRepository, schoolClassCourseRepository);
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
                                              Set.of(coach, otherCoach));
        when(schoolClassRepository.findAllByCoachesKeycloakId(COACH_KEYCLOAK_ID)).thenReturn(List.of(
                schoolClass));
        when(classEnrollmentRepository.countBySchoolClass_IdAndLeftAtIsNull(5L)).thenReturn(12L);
        when(schoolClassCourseRepository.countByClasses_Id(5L)).thenReturn(3L);

        List<SchoolClassSummaryResponseDto> result = schoolClassService.getAllClassesByCoach(
                COACH_KEYCLOAK_ID);

        assertThat(result).containsExactly(new SchoolClassSummaryResponseDto(
                5L, "Java Fall 2026", LocalDate.of(2026, 9, 1), LocalDate.of(2027, 1, 31),
                12L, 3L, 2, Status.ACTIVE));
    }

    @Test
    void getAllClassesByCoach_whenClassHasNoStudentsOrCourses_returnsZeroCounts() {
        givenKnownCoach();
        SchoolClass emptyClass = schoolClass(7L,
                                             "Empty",
                                             TODAY,
                                             TODAY.plusMonths(3),
                                             Set.of(coach));
        when(schoolClassRepository.findAllByCoachesKeycloakId(COACH_KEYCLOAK_ID)).thenReturn(List.of(
                emptyClass));
        when(classEnrollmentRepository.countBySchoolClass_IdAndLeftAtIsNull(7L)).thenReturn(0L);
        when(schoolClassCourseRepository.countByClasses_Id(7L)).thenReturn(0L);

        SchoolClassSummaryResponseDto result = schoolClassService.getAllClassesByCoach(
                COACH_KEYCLOAK_ID).getFirst();

        assertThat(result.studentCount()).isZero();
        assertThat(result.courseCount()).isZero();
        assertThat(result.coachCount()).isEqualTo(1);
    }

    @ParameterizedTest(name = "end date {0} day(s) from today -> status = {1}")
    @CsvSource({
            "-365, PAST",
            "-1,   PAST",
            "0,    ACTIVE",
            "1,    ACTIVE",
            "365,  ACTIVE"
    })
    void getAllClassesByCoach_statusDependsOnEndDateComparedToToday(long daysFromToday,
                                                                    Status expectedStatus) {
        givenKnownCoach();
        SchoolClass schoolClass = schoolClass(3L,
                                              "Class",
                                              TODAY.minusYears(2),
                                              TODAY.plusDays(daysFromToday),
                                              Set.of(coach));
        when(schoolClassRepository.findAllByCoachesKeycloakId(COACH_KEYCLOAK_ID)).thenReturn(List.of(
                schoolClass));
        when(classEnrollmentRepository.countBySchoolClass_IdAndLeftAtIsNull(3L)).thenReturn(1L);
        when(schoolClassCourseRepository.countByClasses_Id(3L)).thenReturn(1L);

        SchoolClassSummaryResponseDto result = schoolClassService.getAllClassesByCoach(
                COACH_KEYCLOAK_ID).getFirst();

        assertThat(result.status()).isEqualTo(expectedStatus);
    }

    @ParameterizedTest(name = "start date {0} day(s) from today -> status = {1}")
    @CsvSource({
            "-365, ACTIVE",
            "-1,   ACTIVE",
            "0,    ACTIVE",
            "1,    FUTURE",
            "365,  FUTURE"
    })
    void getAllClassesByCoach_statusDependsOnStartDateComparedToToday(long daysFromToday,
                                                                      Status expectedStatus) {
        givenKnownCoach();
        SchoolClass schoolClass = schoolClass(3L,
                                              "Class",
                                              TODAY.plusDays(daysFromToday),
                                              TODAY.plusYears(2),
                                              Set.of(coach));
        when(schoolClassRepository.findAllByCoachesKeycloakId(COACH_KEYCLOAK_ID)).thenReturn(List.of(
                schoolClass));
        when(classEnrollmentRepository.countBySchoolClass_IdAndLeftAtIsNull(3L)).thenReturn(1L);
        when(schoolClassCourseRepository.countByClasses_Id(3L)).thenReturn(1L);

        SchoolClassSummaryResponseDto result = schoolClassService.getAllClassesByCoach(
                COACH_KEYCLOAK_ID).getFirst();

        assertThat(result.status()).isEqualTo(expectedStatus);
    }

    @Test
    void getAllClassesByCoach_returnsTheStatusOfEachClass() {
        givenKnownCoach();
        SchoolClass past = schoolClass(1L,
                                       "Past",
                                       TODAY.minusMonths(6),
                                       TODAY.minusDays(1),
                                       Set.of(coach));
        SchoolClass active = schoolClass(2L,
                                         "Active",
                                         TODAY.minusMonths(1),
                                         TODAY.plusMonths(1),
                                         Set.of(coach));
        SchoolClass future = schoolClass(3L,
                                         "Future",
                                         TODAY.plusDays(1),
                                         TODAY.plusMonths(6),
                                         Set.of(coach));
        when(schoolClassRepository.findAllByCoachesKeycloakId(COACH_KEYCLOAK_ID)).thenReturn(List.of(
                past,
                active,
                future));
        when(classEnrollmentRepository.countBySchoolClass_IdAndLeftAtIsNull(any())).thenReturn(0L);
        when(schoolClassCourseRepository.countByClasses_Id(any())).thenReturn(0L);

        List<SchoolClassSummaryResponseDto> result = schoolClassService.getAllClassesByCoach(
                COACH_KEYCLOAK_ID);

        assertThat(result).extracting(SchoolClassSummaryResponseDto::name,
                                      SchoolClassSummaryResponseDto::status)
                          .containsExactly(
                                  tuple("Past", Status.PAST),
                                  tuple("Active", Status.ACTIVE),
                                  tuple("Future", Status.FUTURE));
    }

    @Test
    void createSchoolClass_savesClassWithRequestDataAndCreatorAsOnlyCoach() {
        givenKnownCoach();
        givenSaveReturnsItsArgument();

        schoolClassService.createSchoolClass(CREATE_REQUEST, COACH_KEYCLOAK_ID);

        ArgumentCaptor<SchoolClass> captor = ArgumentCaptor.forClass(SchoolClass.class);
        verify(schoolClassRepository).save(captor.capture());
        SchoolClass saved = captor.getValue();
        assertThat(saved.getName()).isEqualTo("Java Bootcamp 2027");
        assertThat(saved.getStartDate()).isEqualTo(LocalDate.of(2027, 1, 4));
        assertThat(saved.getEndDate()).isEqualTo(LocalDate.of(2027, 6, 30));
        assertThat(saved.getCoaches()).containsExactly(coach);
    }

    @Test
    void createSchoolClass_returnsTheSavedClassAsDto() {
        givenKnownCoach();
        when(schoolClassRepository.save(any(SchoolClass.class))).thenAnswer(invocation -> {
            SchoolClass toSave = invocation.getArgument(0);
            ReflectionTestUtils.setField(toSave, "id", 99L);
            return toSave;
        });

        SchoolClassResponseDto result = schoolClassService.createSchoolClass(CREATE_REQUEST,
                                                                             COACH_KEYCLOAK_ID);

        assertThat(result).isEqualTo(new SchoolClassResponseDto(99L,
                                                                "Java Bootcamp 2027",
                                                                LocalDate.of(2027, 1, 4),
                                                                LocalDate.of(2027, 6, 30),
                                                                Set.of(new UserResponseDto(1L,
                                                                                           "coach@example.com",
                                                                                           "Coach"))));
    }

    @Test
    void createSchoolClass_whenCoachUnknown_throwsCoachNotFoundAndSavesNothing() {
        when(userRepository.findByKeycloakId("kc-ghost")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> schoolClassService.createSchoolClass(CREATE_REQUEST, "kc-ghost"))
                .isInstanceOf(CoachNotFoundException.class)
                .hasMessage("No coach was found for id: kc-ghost");

        verifyNoInteractions(schoolClassRepository);
    }

    @Test
    void getClassOverviewById_returnsClassWithCoachesAndActiveStudents() {
        SchoolClass java = schoolClass(7L, "Java 2026", TODAY.minusMonths(1), TODAY.plusMonths(5),
                                       Set.of(coach, otherCoach));
        User anna = new User(10L, "kc-anna", "anna@example.com", "Anna");
        User bob = new User(11L, "kc-bob", "bob@example.com", "Bob");
        when(schoolClassRepository.findById(7L)).thenReturn(Optional.of(java));
        when(classEnrollmentRepository.findAllBySchoolClass_IdAndLeftAtIsNull(7L))
                .thenReturn(List.of(new ClassEnrollment(anna, java, TODAY.minusMonths(1), null),
                                    new ClassEnrollment(bob, java, TODAY.minusMonths(1), null)));

        SchoolClassOverviewResponseDto result = schoolClassService.getClassOverviewById(7L);

        assertThat(result).isEqualTo(new SchoolClassOverviewResponseDto(
                7L, "Java 2026", TODAY.minusMonths(1), TODAY.plusMonths(5),
                Set.of(new UserResponseDto(1L, "coach@example.com", "Coach"),
                       new UserResponseDto(2L, "other@example.com", "Other Coach")),
                Set.of(new UserResponseDto(10L, "anna@example.com", "Anna"),
                       new UserResponseDto(11L, "bob@example.com", "Bob"))));
    }

    @Test
    void getClassOverviewById_whenClassHasNoStudents_returnsEmptyStudentSet() {
        SchoolClass java = schoolClass(7L, "Java 2026", TODAY, TODAY.plusMonths(6), Set.of(coach));
        when(schoolClassRepository.findById(7L)).thenReturn(Optional.of(java));
        when(classEnrollmentRepository.findAllBySchoolClass_IdAndLeftAtIsNull(7L)).thenReturn(List.of());

        SchoolClassOverviewResponseDto result = schoolClassService.getClassOverviewById(7L);

        assertThat(result.students()).isEmpty();
        assertThat(result.coaches()).hasSize(1);
    }

    @Test
    void getClassOverviewById_whenClassUnknown_throwsClassNotFoundAndDoesNotLookUpStudents() {
        when(schoolClassRepository.findById(999L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> schoolClassService.getClassOverviewById(999L))
                .isInstanceOf(ClassNotFoundException.class)
                .hasMessage("No class was found for id: 999");

        verifyNoInteractions(classEnrollmentRepository);
    }

    @Test
    void getAllClassesByStudent_returnsEveryClassOfTheStudentWithItsStatusSortedByStartDate() {
        User student = new User(10L, "kc-student", "anna@example.com", "Anna");
        SchoolClass future = schoolClass(3L, "Spring 2027", TODAY.plusMonths(1), TODAY.plusMonths(7), Set.of());
        SchoolClass past = schoolClass(1L, "Java 2025", TODAY.minusYears(1), TODAY.minusMonths(6), Set.of(coach));
        SchoolClass active = schoolClass(2L, "Angular 2026", TODAY.minusMonths(1), TODAY.plusMonths(5), Set.of(coach));
        when(classEnrollmentRepository.findAllByStudent_KeycloakId("kc-student")).thenReturn(List.of(
                new ClassEnrollment(student, future, TODAY, null),
                new ClassEnrollment(student, past, TODAY.minusYears(1), TODAY.minusMonths(6)),
                new ClassEnrollment(student, active, TODAY.minusMonths(1), TODAY.minusDays(1))));
        when(classEnrollmentRepository.countBySchoolClass_IdAndLeftAtIsNull(any())).thenReturn(0L);
        when(schoolClassCourseRepository.countByClasses_Id(any())).thenReturn(0L);
        when(classEnrollmentRepository.countBySchoolClass_IdAndLeftAtIsNull(2L)).thenReturn(14L);
        when(schoolClassCourseRepository.countByClasses_Id(2L)).thenReturn(4L);

        List<SchoolClassSummaryResponseDto> result = schoolClassService.getAllClassesByStudent("kc-student");

        assertThat(result).extracting(SchoolClassSummaryResponseDto::name, SchoolClassSummaryResponseDto::status)
                          .containsExactly(tuple("Java 2025", Status.PAST),
                                           tuple("Angular 2026", Status.ACTIVE),
                                           tuple("Spring 2027", Status.FUTURE));
        assertThat(result.get(1)).isEqualTo(new SchoolClassSummaryResponseDto(
                2L, "Angular 2026", TODAY.minusMonths(1), TODAY.plusMonths(5), 14L, 4L, 1, Status.ACTIVE));
    }

    @Test
    void getAllClassesByStudent_leavesOutClassesLeftBeforeOrOnTheirStartDate() {
        User student = new User(10L, "kc-student", "anna@example.com", "Anna");
        SchoolClass leftBefore = schoolClass(1L, "Left before start", TODAY.plusDays(10), TODAY.plusMonths(6), Set.of());
        SchoolClass leftOnStart = schoolClass(2L, "Left on start day", TODAY.minusDays(5), TODAY.plusMonths(6), Set.of());
        SchoolClass current = schoolClass(3L, "Current", TODAY.plusMonths(1), TODAY.plusMonths(7), Set.of());
        when(classEnrollmentRepository.findAllByStudent_KeycloakId("kc-student")).thenReturn(List.of(
                new ClassEnrollment(student, leftBefore, TODAY.minusDays(20), TODAY.minusDays(10)),
                new ClassEnrollment(student, leftOnStart, TODAY.minusDays(10), TODAY.minusDays(5)),
                new ClassEnrollment(student, current, TODAY.minusDays(5), null)));

        List<SchoolClassSummaryResponseDto> result = schoolClassService.getAllClassesByStudent("kc-student");

        assertThat(result).extracting(SchoolClassSummaryResponseDto::name).containsExactly("Current");
    }

    @Test
    void getAllClassesByStudent_listsAClassOnlyOnceWhenTheStudentWasEnrolledTwice() {
        User student = new User(10L, "kc-student", "anna@example.com", "Anna");
        SchoolClass java = schoolClass(1L, "Java 2026", TODAY.minusMonths(1), TODAY.plusMonths(5), Set.of());
        when(classEnrollmentRepository.findAllByStudent_KeycloakId("kc-student")).thenReturn(List.of(
                new ClassEnrollment(student, java, TODAY.minusMonths(2), TODAY.minusDays(3)),
                new ClassEnrollment(student, java, TODAY.minusDays(1), null)));

        List<SchoolClassSummaryResponseDto> result = schoolClassService.getAllClassesByStudent("kc-student");

        assertThat(result).extracting(SchoolClassSummaryResponseDto::id).containsExactly(1L);
    }

    @Test
    void getAllClassesByStudent_whenStudentHasNoEnrollments_returnsEmptyList() {
        when(classEnrollmentRepository.findAllByStudent_KeycloakId("kc-student")).thenReturn(List.of());

        assertThat(schoolClassService.getAllClassesByStudent("kc-student")).isEmpty();
        verifyNoInteractions(schoolClassCourseRepository);
    }

    // ---------- getAllClasses ----------

    @Test
    void getAllClasses_returnsEveryClassSortedByStartDateWithCountsAndStatus() {
        SchoolClass past = schoolClass(1L, "Past", TODAY.minusMonths(6), TODAY.minusDays(1), Set.of(coach));
        SchoolClass active = schoolClass(2L, "Active", TODAY.minusDays(10), TODAY.plusDays(10),
                                         Set.of(coach, otherCoach));
        SchoolClass future = schoolClass(3L, "Future", TODAY.plusDays(1), TODAY.plusMonths(6), Set.of());
        when(schoolClassRepository.findAll(Sort.by("startDate"))).thenReturn(List.of(past, active, future));
        when(classEnrollmentRepository.countBySchoolClass_IdAndLeftAtIsNull(any())).thenReturn(4L);
        when(schoolClassCourseRepository.countByClasses_Id(any())).thenReturn(2L);

        List<SchoolClassSummaryResponseDto> result = schoolClassService.getAllClasses();

        assertThat(result)
                .extracting(SchoolClassSummaryResponseDto::id,
                            SchoolClassSummaryResponseDto::coachCount,
                            SchoolClassSummaryResponseDto::studentCount,
                            SchoolClassSummaryResponseDto::courseCount,
                            SchoolClassSummaryResponseDto::status)
                .containsExactly(
                        tuple(1L, 1, 4L, 2L, Status.PAST),
                        tuple(2L, 2, 4L, 2L, Status.ACTIVE),
                        tuple(3L, 0, 4L, 2L, Status.FUTURE));
        verifyNoInteractions(userRepository);
    }

    @Test
    void getAllClasses_whenThereAreNoClasses_returnsEmptyList() {
        when(schoolClassRepository.findAll(Sort.by("startDate"))).thenReturn(List.of());

        assertThat(schoolClassService.getAllClasses()).isEmpty();
        verifyNoInteractions(classEnrollmentRepository, schoolClassCourseRepository);
    }

    // ---------- getClassById ----------

    @Test
    void getClassById_returnsTheClassAsDto() {
        SchoolClass schoolClass = schoolClass(5L, "Java Fall 2026",
                                              LocalDate.of(2026, 9, 1), LocalDate.of(2027, 1, 31), Set.of());
        when(schoolClassRepository.findById(5L)).thenReturn(Optional.of(schoolClass));

        SchoolClassResponseDto result = schoolClassService.getClassById(5L);

        assertThat(result.id()).isEqualTo(5L);
        assertThat(result.name()).isEqualTo("Java Fall 2026");
        assertThat(result.startDate()).isEqualTo(LocalDate.of(2026, 9, 1));
        assertThat(result.endDate()).isEqualTo(LocalDate.of(2027, 1, 31));
    }

    @Test
    void getClassById_whenClassUnknown_throwsClassNotFound() {
        when(schoolClassRepository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> schoolClassService.getClassById(99L))
                .isInstanceOf(ClassNotFoundException.class)
                .hasMessage("No class was found for id: 99");
    }

    // ---------- updateClass ----------

    @Test
    void updateClass_renamesTheClassWithTheTrimmedName() {
        SchoolClass schoolClass = schoolClass(5L, "Old name",
                                              LocalDate.of(2026, 9, 1), LocalDate.of(2027, 1, 31), Set.of());
        when(schoolClassRepository.findById(5L)).thenReturn(Optional.of(schoolClass));

        SchoolClassResponseDto result = schoolClassService.updateClass(5L,
                                                                       new UpdateClassNameRequestDto("  New name  "));

        assertThat(schoolClass.getName()).isEqualTo("New name");
        assertThat(result.name()).isEqualTo("New name");
    }

    @Test
    void updateClass_whenClassUnknown_throwsClassNotFound() {
        when(schoolClassRepository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> schoolClassService.updateClass(99L, new UpdateClassNameRequestDto("Name")))
                .isInstanceOf(ClassNotFoundException.class);
    }

    private void givenSaveReturnsItsArgument() {
        when(schoolClassRepository.save(any(SchoolClass.class))).thenAnswer(invocation -> invocation.getArgument(
                0));
    }

    private void givenKnownCoach() {
        when(userRepository.findByKeycloakId(COACH_KEYCLOAK_ID)).thenReturn(Optional.of(coach));
    }

    private static SchoolClass schoolClass(Long id, String name, LocalDate start, LocalDate end,
                                           Set<User> coaches) {
        SchoolClass schoolClass = new SchoolClass(name, start, end, coaches);
        ReflectionTestUtils.setField(schoolClass, "id", id);
        return schoolClass;
    }
}