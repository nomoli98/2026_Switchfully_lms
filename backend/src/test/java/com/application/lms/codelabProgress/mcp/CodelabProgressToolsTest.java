package com.application.lms.codelabProgress.mcp;

import com.application.lms.codelabProgress.domain.CodelabProgressStatusEnum;
import com.application.lms.codelabProgress.dtos.*;
import com.application.lms.codelabProgress.service.CodelabProgressService;
import com.application.lms.config.CurrentUser;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class CodelabProgressToolsTest {

    private static final String KEYCLOAK_ID = "kc-user";

    @Mock
    private CodelabProgressService codelabProgressService;

    @Mock
    private CurrentUser currentUser;

    @InjectMocks
    private CodelabProgressTools tools;

    @Test
    void updateMyCodelabProgress_usesLoggedInStudentAndCodelabId() {
        when(currentUser.keycloakId()).thenReturn(KEYCLOAK_ID);
        CodelabProgressResponseDto updated = progress("DONE");
        when(codelabProgressService.updateMyCodelabProgress(
                42L, KEYCLOAK_ID, new CodelabProgressUpdateRequestDto(CodelabProgressStatusEnum.DONE)))
                .thenReturn(updated);

        assertThat(tools.updateMyCodelabProgress(42L, CodelabProgressStatusEnum.DONE)).isEqualTo(updated);
    }

    @Test
    void listMyCodelabProgress_usesLoggedInStudent() {
        when(currentUser.keycloakId()).thenReturn(KEYCLOAK_ID);
        List<CodelabProgressResponseDto> rows = List.of(progress("BUSY"));
        when(codelabProgressService.getAllProgressesByStudentKeycloakId(KEYCLOAK_ID)).thenReturn(rows);

        assertThat(tools.listMyCodelabProgress()).isEqualTo(rows);
    }

    @Test
    void getMyProgressOverview_usesLoggedInStudent() {
        when(currentUser.keycloakId()).thenReturn(KEYCLOAK_ID);
        StudentProgressOverviewDto overview = overview();
        when(codelabProgressService.getMyProgress(KEYCLOAK_ID)).thenReturn(overview);

        assertThat(tools.getMyProgressOverview()).isEqualTo(overview);
    }

    @Test
    void getMyClassesProgress_usesLoggedInCoach() {
        when(currentUser.keycloakId()).thenReturn(KEYCLOAK_ID);
        List<ClassProgressDto> classes = List.of(classProgress());
        when(codelabProgressService.getProgressOfCoachClasses(KEYCLOAK_ID)).thenReturn(classes);

        assertThat(tools.getMyClassesProgress()).isEqualTo(classes);
    }

    @Test
    void getClassProgress_delegates() {
        ClassProgressDto classProgress = classProgress();
        when(codelabProgressService.getClassProgress(4L)).thenReturn(classProgress);

        assertThat(tools.getClassProgress(4L)).isEqualTo(classProgress);
    }

    @Test
    void getStudentProgress_delegates() {
        StudentProgressOverviewDto overview = overview();
        when(codelabProgressService.getStudentProgress(4L, 7L)).thenReturn(overview);

        assertThat(tools.getStudentProgress(4L, 7L)).isEqualTo(overview);
    }

    @Test
    void listClassCodelabProgress_delegates() {
        List<CodelabProgressResponseDto> rows = List.of(progress("STUCK"));
        when(codelabProgressService.getAllProgressesBySchoolClass(4L)).thenReturn(rows);

        assertThat(tools.listClassCodelabProgress(4L)).isEqualTo(rows);
    }

    @Test
    void listCodelabProgress_delegates() {
        List<CodelabProgressResponseDto> rows = List.of(progress("STUCK"));
        when(codelabProgressService.getAllProgressesByCodelabs(42L)).thenReturn(rows);

        assertThat(tools.listCodelabProgress(42L)).isEqualTo(rows);
    }

    @Test
    void listStudentCodelabProgress_delegates() {
        List<CodelabProgressResponseDto> rows = List.of(progress("DONE"));
        when(codelabProgressService.getAllProgressesByStudent(7L)).thenReturn(rows);

        assertThat(tools.listStudentCodelabProgress(7L)).isEqualTo(rows);
    }

    private static CodelabProgressResponseDto progress(String status) {
        return new CodelabProgressResponseDto(1L, 7L, 4L, 42L, status);
    }

    private static ClassProgressDto classProgress() {
        return new ClassProgressDto(4L, "Java", 50, List.of(new StudentProgressDto(7L, "Anna", 50)));
    }

    private static StudentProgressOverviewDto overview() {
        return new StudentProgressOverviewDto(7L, 4L, 5, 10, 50, List.of(), List.of(), List.of());
    }
}