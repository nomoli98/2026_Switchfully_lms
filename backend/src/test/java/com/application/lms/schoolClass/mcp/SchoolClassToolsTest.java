package com.application.lms.schoolClass.mcp;

import com.application.lms.config.CurrentUser;
import com.application.lms.schoolClass.domain.Status;
import com.application.lms.schoolClass.dtos.*;
import com.application.lms.schoolClass.service.SchoolClassService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.List;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class SchoolClassToolsTest {

    private static final String KEYCLOAK_ID = "kc-user";
    private static final LocalDate START = LocalDate.of(2027, 3, 1);
    private static final LocalDate END = LocalDate.of(2027, 9, 1);

    @Mock
    private SchoolClassService schoolClassService;

    @Mock
    private CurrentUser currentUser;

    @InjectMocks
    private SchoolClassTools tools;

    @Test
    void listMyClasses_usesLoggedInCoach() {
        when(currentUser.keycloakId()).thenReturn(KEYCLOAK_ID);
        List<SchoolClassSummaryResponseDto> classes = List.of(summary());
        when(schoolClassService.getAllClassesByCoach(KEYCLOAK_ID)).thenReturn(classes);

        assertThat(tools.listMyClasses()).isEqualTo(classes);
    }

    @Test
    void listAllClasses_delegates() {
        List<SchoolClassSummaryResponseDto> classes = List.of(summary());
        when(schoolClassService.getAllClasses()).thenReturn(classes);

        assertThat(tools.listAllClasses()).isEqualTo(classes);
    }

    @Test
    void createClass_parsesDatesAndUsesLoggedInCoach() {
        when(currentUser.keycloakId()).thenReturn(KEYCLOAK_ID);
        SchoolClassResponseDto created = response();
        when(schoolClassService.createSchoolClass(new SchoolClassRequestDto("Java 2027", START, END), KEYCLOAK_ID))
                .thenReturn(created);

        assertThat(tools.createClass("Java 2027", "2027-03-01", "2027-09-01")).isEqualTo(created);
    }

    @Test
    void createClass_invalidDate_throwsBeforeCallingService() {
        assertThatThrownBy(() -> tools.createClass("Java 2027", "01/03/2027", "2027-09-01"))
                .isInstanceOf(DateTimeParseException.class);

        verify(schoolClassService, never()).createSchoolClass(any(), any());
    }

    @Test
    void renameClass_buildsUpdateDto() {
        SchoolClassResponseDto renamed = response();
        when(schoolClassService.updateClass(4L, new UpdateClassNameRequestDto("Java 2027"))).thenReturn(renamed);

        assertThat(tools.renameClass(4L, "Java 2027")).isEqualTo(renamed);
    }

    @Test
    void listMyEnrolledClasses_usesLoggedInStudent() {
        when(currentUser.keycloakId()).thenReturn(KEYCLOAK_ID);
        List<SchoolClassSummaryResponseDto> classes = List.of(summary());
        when(schoolClassService.getAllClassesByStudent(KEYCLOAK_ID)).thenReturn(classes);

        assertThat(tools.listMyEnrolledClasses()).isEqualTo(classes);
    }

    @Test
    void listFutureClasses_delegates() {
        List<SchoolClassResponseDto> classes = List.of(response());
        when(schoolClassService.getAllFutureClasses()).thenReturn(classes);

        assertThat(tools.listFutureClasses()).isEqualTo(classes);
    }

    @Test
    void getSchoolClass_delegates() {
        SchoolClassResponseDto schoolClass = response();
        when(schoolClassService.getClassById(4L)).thenReturn(schoolClass);

        assertThat(tools.getSchoolClass(4L)).isEqualTo(schoolClass);
    }

    @Test
    void getClassOverview_delegates() {
        SchoolClassOverviewResponseDto overview =
                new SchoolClassOverviewResponseDto(4L, "Java 2027", START, END, Set.of(), Set.of());
        when(schoolClassService.getClassOverviewById(4L)).thenReturn(overview);

        assertThat(tools.getClassOverview(4L)).isEqualTo(overview);
    }

    private static SchoolClassSummaryResponseDto summary() {
        return new SchoolClassSummaryResponseDto(4L, "Java 2027", START, END, 10L, 2L, 1, Status.FUTURE);
    }

    private static SchoolClassResponseDto response() {
        return new SchoolClassResponseDto(4L, "Java 2027", START, END, Set.of());
    }
}