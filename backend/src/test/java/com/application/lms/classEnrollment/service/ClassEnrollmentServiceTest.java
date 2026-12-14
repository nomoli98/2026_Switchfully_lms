package com.application.lms.classEnrollment.service;

import com.application.lms.classEnrollment.domain.ClassEnrollment;
import com.application.lms.classEnrollment.dtos.ClassEnrollmentResponseDto;
import com.application.lms.classEnrollment.mapper.ClassEnrollmentMapper;
import com.application.lms.classEnrollment.repository.ClassEnrollmentRepository;
import com.application.lms.codelab.domain.Codelab;
import com.application.lms.codelab.service.CodelabService;
import com.application.lms.codelabProgress.service.CodelabProgressService;
import com.application.lms.exception.ConflictException;
import com.application.lms.exception.notFound.ClassNotFoundException;
import com.application.lms.exception.notFound.StudentNotFoundException;
import com.application.lms.schoolClass.domain.SchoolClass;
import com.application.lms.schoolClass.mappers.SchoolClassMapper;
import com.application.lms.schoolClass.repository.SchoolClassRepository;
import com.application.lms.user.domain.User;
import com.application.lms.user.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ClassEnrollmentServiceTest {

    private static final String KEYCLOAK_ID = "kc-student";
    private static final LocalDate TODAY = LocalDate.of(2026, 12, 9);

    @Mock
    private UserRepository userRepository;

    @Mock
    private SchoolClassRepository schoolClassRepository;

    @Mock
    private ClassEnrollmentRepository classEnrollmentRepository;

    @Mock
    private CodelabProgressService codelabProgressService;

    @Mock
    private CodelabService codelabService;

    private ClassEnrollmentService classEnrollmentService;

    private User student;

    @BeforeEach
    void setUp() {
        Clock clock = Clock.fixed(Instant.parse("2026-12-09T10:00:00Z"), ZoneOffset.UTC);
        // the mappers have no state, so the real ones are used instead of mocks
        classEnrollmentService = new ClassEnrollmentService(userRepository,
                                                            schoolClassRepository,
                                                            classEnrollmentRepository,
                                                            codelabProgressService,
                                                            codelabService,
                                                            new ClassEnrollmentMapper(new SchoolClassMapper()),
                                                            clock);
        student = new User(1L, KEYCLOAK_ID, "anna@example.com", "Anna");
    }

    // ---------- getCurrentEnrollment ----------

    @Test
    void getCurrentEnrollment_returnsTheEnrollmentTheStudentHasNotLeft() {
        SchoolClass java = classWithId(10L, "Java", TODAY.plusDays(30));
        when(classEnrollmentRepository.findByStudent_KeycloakIdAndLeftAtIsNull(KEYCLOAK_ID))
                .thenReturn(Optional.of(enrollmentWithId(5L, java, null)));

        Optional<ClassEnrollmentResponseDto> result = classEnrollmentService.getCurrentEnrollment(KEYCLOAK_ID);

        assertThat(result).isPresent();
        assertThat(result.get().id()).isEqualTo(5L);
        assertThat(result.get().schoolClass().name()).isEqualTo("Java");
    }

    @Test
    void getCurrentEnrollment_studentWithoutClass_returnsEmpty() {
        when(classEnrollmentRepository.findByStudent_KeycloakIdAndLeftAtIsNull(KEYCLOAK_ID)).thenReturn(Optional.empty());

        assertThat(classEnrollmentService.getCurrentEnrollment(KEYCLOAK_ID)).isEmpty();
    }

    // ---------- enrollStudent ----------

    @Test
    void enrollStudent_withoutCurrentClass_createsAnEnrollmentStartingToday() {
        SchoolClass java = classWithId(10L, "Java", TODAY.plusDays(30));
        givenStudentAndClass(java);
        when(classEnrollmentRepository.findByStudent_KeycloakIdAndLeftAtIsNull(KEYCLOAK_ID)).thenReturn(Optional.empty());
        when(classEnrollmentRepository.save(any(ClassEnrollment.class))).thenAnswer(call -> call.getArgument(0));

        ClassEnrollmentResponseDto result = classEnrollmentService.enrollStudent(KEYCLOAK_ID, 10L);

        assertThat(result.studentId()).isEqualTo(1L);
        assertThat(result.schoolClass().id()).isEqualTo(10L);
        assertThat(result.joinedAt()).isEqualTo(TODAY);
        assertThat(result.leftAt()).isNull();
    }

    @Test
    void enrollStudent_alreadyInAnotherClass_closesTheOldEnrollmentAndCreatesANewOne() {
        SchoolClass oldClass = classWithId(9L, "Old", TODAY.plusDays(10));
        SchoolClass newClass = classWithId(10L, "New", TODAY.plusDays(30));
        ClassEnrollment oldEnrollment = enrollmentWithId(5L, oldClass, null);
        givenStudentAndClass(newClass);
        when(classEnrollmentRepository.findByStudent_KeycloakIdAndLeftAtIsNull(KEYCLOAK_ID)).thenReturn(Optional.of(oldEnrollment));
        when(classEnrollmentRepository.save(any(ClassEnrollment.class))).thenAnswer(call -> call.getArgument(0));

        ClassEnrollmentResponseDto result = classEnrollmentService.enrollStudent(KEYCLOAK_ID, 10L);

        assertThat(oldEnrollment.getLeftAt()).isEqualTo(TODAY);
        ArgumentCaptor<ClassEnrollment> saved = ArgumentCaptor.forClass(ClassEnrollment.class);
        verify(classEnrollmentRepository).save(saved.capture());
        assertThat(saved.getValue().getSchoolClass()).isSameAs(newClass);
        assertThat(result.schoolClass().id()).isEqualTo(10L);
    }

    @Test
    void enrollStudent_sameClassAgain_keepsTheExistingEnrollment() {
        SchoolClass java = classWithId(10L, "Java", TODAY.plusDays(30));
        ClassEnrollment current = enrollmentWithId(5L, java, null);
        givenStudentAndClass(java);
        when(classEnrollmentRepository.findByStudent_KeycloakIdAndLeftAtIsNull(KEYCLOAK_ID)).thenReturn(Optional.of(current));

        ClassEnrollmentResponseDto result = classEnrollmentService.enrollStudent(KEYCLOAK_ID, 10L);

        assertThat(result.id()).isEqualTo(5L);
        assertThat(current.getLeftAt()).isNull();
        verify(classEnrollmentRepository, never()).save(any());
    }

    @Test
    void enrollStudent_classAlreadyStarted_throwsConflict() {
        givenStudentAndClass(classWithId(10L, "Started", TODAY));

        assertThatThrownBy(() -> classEnrollmentService.enrollStudent(KEYCLOAK_ID, 10L))
                .isInstanceOf(ConflictException.class)
                .hasMessage("Class 10 has already started");
        verify(classEnrollmentRepository, never()).save(any());
    }

    @Test
    void enrollStudent_unknownStudent_throwsNotFound() {
        when(userRepository.findByKeycloakId(KEYCLOAK_ID)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> classEnrollmentService.enrollStudent(KEYCLOAK_ID, 10L))
                .isInstanceOf(StudentNotFoundException.class);
    }

    @Test
    void enrollStudent_unknownClass_throwsNotFound() {
        when(userRepository.findByKeycloakId(KEYCLOAK_ID)).thenReturn(Optional.of(student));
        when(schoolClassRepository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> classEnrollmentService.enrollStudent(KEYCLOAK_ID, 99L))
                .isInstanceOf(ClassNotFoundException.class);
    }

    // ---------- enrollStudent: codelab progress ----------

    @Test
    void enrollStudent_createsAProgressForEveryCodelabOfTheClass() {
        SchoolClass java = classWithId(10L, "Java", TODAY.plusDays(30));
        givenStudentAndClass(java);
        when(classEnrollmentRepository.findByStudent_KeycloakIdAndLeftAtIsNull(KEYCLOAK_ID)).thenReturn(Optional.empty());
        when(classEnrollmentRepository.save(any(ClassEnrollment.class))).thenAnswer(call -> call.getArgument(0));
        Codelab helloWorld = new Codelab("Hello world", null, 1L);
        Codelab fizzBuzz = new Codelab("FizzBuzz", null, 2L);
        when(codelabService.getAllCodelabBySchoolClass(10L)).thenReturn(List.of(helloWorld, fizzBuzz));

        classEnrollmentService.enrollStudent(KEYCLOAK_ID, 10L);

        ArgumentCaptor<ClassEnrollment> saved = ArgumentCaptor.forClass(ClassEnrollment.class);
        verify(classEnrollmentRepository).save(saved.capture());
        verify(codelabProgressService).createCodelabsProgress(saved.getValue(), helloWorld);
        verify(codelabProgressService).createCodelabsProgress(saved.getValue(), fizzBuzz);
    }

    @Test
    void enrollStudent_savesTheEnrollmentBeforeCreatingTheProgress() {
        SchoolClass java = classWithId(10L, "Java", TODAY.plusDays(30));
        givenStudentAndClass(java);
        when(classEnrollmentRepository.findByStudent_KeycloakIdAndLeftAtIsNull(KEYCLOAK_ID)).thenReturn(Optional.empty());
        when(classEnrollmentRepository.save(any(ClassEnrollment.class))).thenAnswer(call -> call.getArgument(0));
        Codelab helloWorld = new Codelab("Hello world", null, 1L);
        when(codelabService.getAllCodelabBySchoolClass(10L)).thenReturn(List.of(helloWorld));

        classEnrollmentService.enrollStudent(KEYCLOAK_ID, 10L);

        var order = inOrder(classEnrollmentRepository, codelabProgressService);
        order.verify(classEnrollmentRepository).save(any(ClassEnrollment.class));
        order.verify(codelabProgressService).createCodelabsProgress(any(ClassEnrollment.class), any(Codelab.class));
    }

    @Test
    void enrollStudent_classWithoutCodelabs_createsNoProgress() {
        SchoolClass java = classWithId(10L, "Java", TODAY.plusDays(30));
        givenStudentAndClass(java);
        when(classEnrollmentRepository.findByStudent_KeycloakIdAndLeftAtIsNull(KEYCLOAK_ID)).thenReturn(Optional.empty());
        when(classEnrollmentRepository.save(any(ClassEnrollment.class))).thenAnswer(call -> call.getArgument(0));
        when(codelabService.getAllCodelabBySchoolClass(10L)).thenReturn(List.of());

        classEnrollmentService.enrollStudent(KEYCLOAK_ID, 10L);

        verify(codelabProgressService, never()).createCodelabsProgress(any(), any());
    }

    @Test
    void enrollStudent_sameClassAgain_createsNoNewProgress() {
        SchoolClass java = classWithId(10L, "Java", TODAY.plusDays(30));
        givenStudentAndClass(java);
        when(classEnrollmentRepository.findByStudent_KeycloakIdAndLeftAtIsNull(KEYCLOAK_ID))
                .thenReturn(Optional.of(enrollmentWithId(5L, java, null)));

        classEnrollmentService.enrollStudent(KEYCLOAK_ID, 10L);

        verify(codelabService, never()).getAllCodelabBySchoolClass(any());
        verify(codelabProgressService, never()).createCodelabsProgress(any(), any());
    }

    @Test
    void enrollStudent_classAlreadyStarted_createsNoProgress() {
        givenStudentAndClass(classWithId(10L, "Started", TODAY));

        assertThatThrownBy(() -> classEnrollmentService.enrollStudent(KEYCLOAK_ID, 10L))
                .isInstanceOf(ConflictException.class);

        verify(codelabProgressService, never()).createCodelabsProgress(any(), any());
    }

    private void givenStudentAndClass(SchoolClass schoolClass) {
        when(userRepository.findByKeycloakId(KEYCLOAK_ID)).thenReturn(Optional.of(student));
        when(schoolClassRepository.findById(schoolClass.getId())).thenReturn(Optional.of(schoolClass));
    }

    private SchoolClass classWithId(Long id, String name, LocalDate start) {
        SchoolClass schoolClass = new SchoolClass(name, start, start.plusMonths(6), new HashSet<>());
        ReflectionTestUtils.setField(schoolClass, "id", id);
        return schoolClass;
    }

    private ClassEnrollment enrollmentWithId(Long id, SchoolClass schoolClass, LocalDate leftAt) {
        ClassEnrollment enrollment = new ClassEnrollment(student, schoolClass, TODAY.minusDays(5), leftAt);
        ReflectionTestUtils.setField(enrollment, "id", id);
        return enrollment;
    }
}
