package com.application.lms.codelabProgress.service;

import com.application.lms.classEnrollment.domain.ClassEnrollment;
import com.application.lms.classEnrollment.repository.ClassEnrollmentRepository;
import com.application.lms.codelab.domain.Codelab;
import com.application.lms.codelab.repository.CodelabRepository;
import com.application.lms.codelabProgress.domain.CodelabProgress;
import com.application.lms.codelabProgress.domain.CodelabProgressStatusEnum;
import com.application.lms.codelabProgress.dtos.CodelabProgressResponseDto;
import com.application.lms.codelabProgress.dtos.CodelabProgressUpdateRequestDto;
import com.application.lms.codelabProgress.mapper.CodelabProgressMapper;
import com.application.lms.codelabProgress.repository.CodelabProgressRepository;
import com.application.lms.exception.notFound.CodelabProgressNotFoundException;
import com.application.lms.schoolClass.domain.SchoolClass;
import com.application.lms.schoolClass.repository.SchoolClassRepository;
import com.application.lms.schoolClassCourse.repository.SchoolClassCourseRepository;
import com.application.lms.user.domain.User;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.test.util.ReflectionTestUtils;

import java.time.*;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class CodelabProgressServiceTest {

    private static final LocalDateTime NOW = LocalDateTime.of(2026, 12, 9, 10, 0);
    private static final LocalDateTime YESTERDAY = NOW.minusDays(1);

    @Mock
    private CodelabProgressRepository codelabProgressRepository;

    @Mock
    private CodelabRepository codelabRepository;

    @Mock
    private ClassEnrollmentRepository classEnrollmentRepository;

    @Mock
    private SchoolClassRepository schoolClassRepository;

    @Mock
    private SchoolClassCourseRepository schoolClassCourseRepository;

    private CodelabProgressService codelabProgressService;

    private ClassEnrollment enrollment;

    @BeforeEach
    void setUp() {
        Clock clock = Clock.fixed(Instant.parse("2026-12-09T10:00:00Z"), ZoneOffset.UTC);
        // the mapper has no state, so the real one is used instead of a mock
        codelabProgressService = new CodelabProgressService(codelabRepository,
                codelabProgressRepository,
                classEnrollmentRepository,
                schoolClassRepository,
                schoolClassCourseRepository,
                new CodelabProgressMapper(),
                clock);
        enrollment = enrollment(1L, 10L);
    }

    // ---------- createCodelabsProgress ----------

    @Test
    void createCodelabsProgress_savesANotStartedProgressStampedWithNow() {
        Codelab helloWorld = codelab(100L);

        codelabProgressService.createCodelabsProgress(enrollment, helloWorld);

        ArgumentCaptor<CodelabProgress> saved = ArgumentCaptor.forClass(CodelabProgress.class);
        verify(codelabProgressRepository).save(saved.capture());
        assertThat(saved.getValue().getClassEnrollment()).isSameAs(enrollment);
        assertThat(saved.getValue().getCodelab()).isSameAs(helloWorld);
        assertThat(saved.getValue().getStatus()).isEqualTo(CodelabProgressStatusEnum.NOT_STARTED);
        assertThat(saved.getValue().getUpdatedAt()).isEqualTo(NOW);
    }

    // ---------- updateCodelabProgress ----------

    @Test
    void updateCodelabProgress_changesTheStatusAndReturnsIt() {
        CodelabProgress progress = progress(5L, codelab(100L), CodelabProgressStatusEnum.NOT_STARTED);
        when(codelabProgressRepository.findById(5L)).thenReturn(Optional.of(progress));

        CodelabProgressResponseDto result = codelabProgressService.updateCodelabProgress(
                5L, "kc-1", new CodelabProgressUpdateRequestDto(CodelabProgressStatusEnum.STUCK));

        assertThat(result).isEqualTo(new CodelabProgressResponseDto(5L, 1L, 10L, 100L, "STUCK"));
        assertThat(progress.getStatus()).isEqualTo(CodelabProgressStatusEnum.STUCK);
    }

    @Test
    void updateCodelabProgress_movesTheTimestampToNow() {
        CodelabProgress progress = progress(5L, codelab(100L), CodelabProgressStatusEnum.BUSY);
        when(codelabProgressRepository.findById(5L)).thenReturn(Optional.of(progress));

        codelabProgressService.updateCodelabProgress(5L, "kc-1", new CodelabProgressUpdateRequestDto(CodelabProgressStatusEnum.DONE));

        assertThat(progress.getUpdatedAt()).isEqualTo(NOW);
    }

    @Test
    void updateCodelabProgress_reliesOnTheTransactionAndDoesNotCallSave() {
        CodelabProgress progress = progress(5L, codelab(100L), CodelabProgressStatusEnum.BUSY);
        when(codelabProgressRepository.findById(5L)).thenReturn(Optional.of(progress));

        codelabProgressService.updateCodelabProgress(5L, "kc-1", new CodelabProgressUpdateRequestDto(CodelabProgressStatusEnum.DONE));

        verify(codelabProgressRepository, never()).save(any());
    }

    @Test
    void updateCodelabProgress_progressOfAnotherStudent_throwsAccessDeniedAndChangesNothing() {
        CodelabProgress progress = progress(5L, codelab(100L), CodelabProgressStatusEnum.BUSY);
        when(codelabProgressRepository.findById(5L)).thenReturn(Optional.of(progress));

        assertThatThrownBy(() -> codelabProgressService.updateCodelabProgress(
                5L, "kc-someone-else", new CodelabProgressUpdateRequestDto(CodelabProgressStatusEnum.DONE)))
                .isInstanceOf(AccessDeniedException.class);

        assertThat(progress.getStatus()).isEqualTo(CodelabProgressStatusEnum.BUSY);
        assertThat(progress.getUpdatedAt()).isEqualTo(YESTERDAY);
    }

    @Test
    void updateCodelabProgress_unknownId_throwsNotFound() {
        when(codelabProgressRepository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> codelabProgressService.updateCodelabProgress(
                99L, "kc-1", new CodelabProgressUpdateRequestDto(CodelabProgressStatusEnum.DONE)))
                .isInstanceOf(CodelabProgressNotFoundException.class)
                .hasMessage("No codelab progress was found for id: 99");
    }

    // ---------- getAllProgressesByStudent ----------

    @Test
    void getAllProgressesByStudent_mapsEveryProgressOfTheStudent() {
        when(codelabProgressRepository.getAllByClassEnrollment_Student_Id(1L)).thenReturn(List.of(
                progress(5L, codelab(100L), CodelabProgressStatusEnum.DONE),
                progress(6L, codelab(101L), CodelabProgressStatusEnum.BUSY)));

        List<CodelabProgressResponseDto> result = codelabProgressService.getAllProgressesByStudent(1L);

        assertThat(result).containsExactly(
                new CodelabProgressResponseDto(5L, 1L, 10L, 100L, "DONE"),
                new CodelabProgressResponseDto(6L, 1L, 10L, 101L, "BUSY"));
    }

    @Test
    void getAllProgressesByStudent_withoutProgress_returnsEmptyList() {
        when(codelabProgressRepository.getAllByClassEnrollment_Student_Id(1L)).thenReturn(List.of());

        assertThat(codelabProgressService.getAllProgressesByStudent(1L)).isEmpty();
    }

    // ---------- getAllProgressesByStudentKeycloakId ----------

    @Test
    void getAllProgressesByStudentKeycloakId_mapsEveryProgressOfTheStudent() {
        when(codelabProgressRepository.getAllByClassEnrollment_Student_KeycloakId("kc-student")).thenReturn(List.of(
                progress(5L, codelab(100L), CodelabProgressStatusEnum.FEEDBACK_NEEDED)));

        List<CodelabProgressResponseDto> result = codelabProgressService.getAllProgressesByStudentKeycloakId("kc-student");

        assertThat(result).containsExactly(new CodelabProgressResponseDto(5L, 1L, 10L, 100L, "FEEDBACK_NEEDED"));
    }

    @Test
    void getAllProgressesByStudentKeycloakId_withoutProgress_returnsEmptyList() {
        when(codelabProgressRepository.getAllByClassEnrollment_Student_KeycloakId("kc-student")).thenReturn(List.of());

        assertThat(codelabProgressService.getAllProgressesByStudentKeycloakId("kc-student")).isEmpty();
    }

    // ---------- getAllProgressesByCoach ----------

    @Test
    void getAllProgressesByCoach_mapsEveryProgressOfTheCoachesClasses() {
        when(codelabProgressRepository.getAllByClassEnrollment_SchoolClass_Coaches_IdAndClassEnrollment_LeftAtIsNull(7L))
                .thenReturn(List.of(progress(5L, codelab(100L), CodelabProgressStatusEnum.TESTING)));

        List<CodelabProgressResponseDto> result = codelabProgressService.getAllProgressesByCoach(7L);

        assertThat(result).containsExactly(new CodelabProgressResponseDto(5L, 1L, 10L, 100L, "TESTING"));
    }

    @Test
    void getAllProgressesByCoach_withoutProgress_returnsEmptyList() {
        when(codelabProgressRepository.getAllByClassEnrollment_SchoolClass_Coaches_IdAndClassEnrollment_LeftAtIsNull(7L))
                .thenReturn(List.of());

        assertThat(codelabProgressService.getAllProgressesByCoach(7L)).isEmpty();
    }

    // ---------- getAllProgressesByCoachKeycloakId ----------

    @Test
    void getAllProgressesByCoachKeycloakId_mapsEveryProgressOfTheCoachesClasses() {
        when(codelabProgressRepository
                .findDistinctByClassEnrollment_SchoolClass_Coaches_KeycloakIdAndClassEnrollment_LeftAtIsNull("kc-coach"))
                .thenReturn(List.of(
                        progress(5L, codelab(100L), CodelabProgressStatusEnum.STUCK),
                        progress(6L, codelab(101L), CodelabProgressStatusEnum.DONE)));

        List<CodelabProgressResponseDto> result = codelabProgressService.getAllProgressesByCoachKeycloakId("kc-coach");

        assertThat(result).containsExactly(
                new CodelabProgressResponseDto(5L, 1L, 10L, 100L, "STUCK"),
                new CodelabProgressResponseDto(6L, 1L, 10L, 101L, "DONE"));
    }

    @Test
    void getAllProgressesByCoachKeycloakId_passesTheKeycloakIdUnchanged() {
        codelabProgressService.getAllProgressesByCoachKeycloakId("kc-coach-42");

        verify(codelabProgressRepository)
                .findDistinctByClassEnrollment_SchoolClass_Coaches_KeycloakIdAndClassEnrollment_LeftAtIsNull("kc-coach-42");
    }

    @Test
    void getAllProgressesByCoachKeycloakId_withoutProgress_returnsEmptyList() {
        when(codelabProgressRepository
                .findDistinctByClassEnrollment_SchoolClass_Coaches_KeycloakIdAndClassEnrollment_LeftAtIsNull("kc-coach"))
                .thenReturn(List.of());

        assertThat(codelabProgressService.getAllProgressesByCoachKeycloakId("kc-coach")).isEmpty();
    }

    // ---------- getAllProgressesByCodelabs ----------

    @Test
    void getAllProgressesByCodelabs_keepsTheOrderOfTheRepository() {
        ClassEnrollment other = enrollment(2L, 11L);
        Codelab helloWorld = codelab(100L);
        when(codelabProgressRepository
                .getAllByCodelab_IdAndClassEnrollment_LeftAtIsNullOrderByClassEnrollment_SchoolClass_NameAsc(100L))
                .thenReturn(List.of(
                        new CodelabProgress(other, helloWorld, CodelabProgressStatusEnum.REFACTORING, YESTERDAY),
                        new CodelabProgress(enrollment, helloWorld, CodelabProgressStatusEnum.NOT_STARTED, YESTERDAY)));

        List<CodelabProgressResponseDto> result = codelabProgressService.getAllProgressesByCodelabs(100L);

        assertThat(result).containsExactly(
                new CodelabProgressResponseDto(null, 2L, 11L, 100L, "REFACTORING"),
                new CodelabProgressResponseDto(null, 1L, 10L, 100L, "NOT_STARTED"));
    }

    @Test
    void getAllProgressesByCodelabs_withoutProgress_returnsEmptyList() {
        when(codelabProgressRepository
                .getAllByCodelab_IdAndClassEnrollment_LeftAtIsNullOrderByClassEnrollment_SchoolClass_NameAsc(100L))
                .thenReturn(List.of());

        assertThat(codelabProgressService.getAllProgressesByCodelabs(100L)).isEmpty();
    }

    // ---------- getAllProgressesBySchoolClass ----------

    @Test
    void getAllProgressesBySchoolClass_mapsEveryProgressOfTheClass() {
        when(codelabProgressRepository.getAllByClassEnrollment_SchoolClass_IdAndClassEnrollment_LeftAtIsNull(10L))
                .thenReturn(List.of(
                        progress(5L, codelab(100L), CodelabProgressStatusEnum.DONE),
                        progress(6L, codelab(101L), CodelabProgressStatusEnum.STUCK)));

        List<CodelabProgressResponseDto> result = codelabProgressService.getAllProgressesBySchoolClass(10L);

        assertThat(result).containsExactly(
                new CodelabProgressResponseDto(5L, 1L, 10L, 100L, "DONE"),
                new CodelabProgressResponseDto(6L, 1L, 10L, 101L, "STUCK"));
    }

    @Test
    void getAllProgressesBySchoolClass_withoutProgress_returnsEmptyList() {
        when(codelabProgressRepository.getAllByClassEnrollment_SchoolClass_IdAndClassEnrollment_LeftAtIsNull(10L))
                .thenReturn(List.of());

        assertThat(codelabProgressService.getAllProgressesBySchoolClass(10L)).isEmpty();
    }

    // ---------- updateMyCodelabProgress ----------

    @Test
    void updateMyCodelabProgress_changesTheRowOfTheCurrentClass() {
        CodelabProgress progress = progress(5L, codelab(42L), CodelabProgressStatusEnum.BUSY);
        when(codelabProgressRepository
                .findByCodelab_IdAndClassEnrollment_Student_KeycloakIdAndClassEnrollment_LeftAtIsNull(42L, "kc-1"))
                .thenReturn(Optional.of(progress));

        CodelabProgressResponseDto result = codelabProgressService.updateMyCodelabProgress(42L, "kc-1",
                new CodelabProgressUpdateRequestDto(CodelabProgressStatusEnum.DONE));

        assertThat(result).isEqualTo(new CodelabProgressResponseDto(5L, 1L, 10L, 42L, "DONE"));
        assertThat(progress.getStatus()).isEqualTo(CodelabProgressStatusEnum.DONE);
        assertThat(progress.getUpdatedAt()).isEqualTo(NOW);
    }

    @Test
    void updateMyCodelabProgress_noRowInCurrentClass_throwsWithCodelabId() {
        when(codelabProgressRepository
                .findByCodelab_IdAndClassEnrollment_Student_KeycloakIdAndClassEnrollment_LeftAtIsNull(42L, "kc-1"))
                .thenReturn(Optional.empty());

        assertThatThrownBy(() -> codelabProgressService.updateMyCodelabProgress(42L, "kc-1",
                new CodelabProgressUpdateRequestDto(CodelabProgressStatusEnum.DONE)))
                .isInstanceOf(CodelabProgressNotFoundException.class)
                .hasMessageContaining("codelab 42");
    }

    // ---------- helpers ----------

    private ClassEnrollment enrollment(Long studentId, Long classId) {
        User student = new User(studentId, "kc-" + studentId, studentId + "@example.com", "Student " + studentId);
        SchoolClass schoolClass = new SchoolClass("Class " + classId, LocalDate.of(2026, 9, 1), LocalDate.of(2027, 6, 1), new HashSet<>());
        ReflectionTestUtils.setField(schoolClass, "id", classId);
        return new ClassEnrollment(student, schoolClass, LocalDate.of(2026, 12, 1), null);
    }

    private Codelab codelab(Long id) {
        Codelab codelab = new Codelab("Codelab " + id, null, 1L);
        ReflectionTestUtils.setField(codelab, "id", id);
        return codelab;
    }

    private CodelabProgress progress(Long id, Codelab codelab, CodelabProgressStatusEnum status) {
        CodelabProgress progress = new CodelabProgress(enrollment, codelab, status, YESTERDAY);
        ReflectionTestUtils.setField(progress, "id", id);
        return progress;
    }
}
