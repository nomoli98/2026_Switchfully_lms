package com.application.lms.schoolClassCoach.mcp;

import com.application.lms.config.CurrentUser;
import com.application.lms.schoolClassCoach.dtos.AssignableCoachResponseDto;
import com.application.lms.schoolClassCoach.service.SchoolClassCoachService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class SchoolClassCoachToolsTest {

    private static final String CALLER = "kc-anna";

    @Mock
    private SchoolClassCoachService schoolClassCoachService;

    @Mock
    private CurrentUser currentUser;

    @InjectMocks
    private SchoolClassCoachTools tools;

    @BeforeEach
    void loggedIn() {
        when(currentUser.keycloakId()).thenReturn(CALLER);
    }

    @Test
    void listAssignableCoaches_passesLoggedInCoachAsCaller() {
        List<AssignableCoachResponseDto> coaches =
                List.of(new AssignableCoachResponseDto("kc-bob", "Bob", "bob@example.com", false));
        when(schoolClassCoachService.getAssignableCoaches(4L, CALLER)).thenReturn(coaches);

        assertThat(tools.listAssignableCoaches(4L)).isEqualTo(coaches);
    }

    @Test
    void addCoachesToClass_passesKeycloakIdsAndCaller() {
        String result = tools.addCoachesToClass(4L, List.of("kc-bob", "kc-charlie"));

        verify(schoolClassCoachService).addCoaches(4L, List.of("kc-bob", "kc-charlie"), CALLER);
        assertThat(result).contains("kc-bob").contains("class 4");
    }

    @Test
    void removeCoachFromClass_passesCoachIdAndCaller() {
        String result = tools.removeCoachFromClass(4L, 12L);

        verify(schoolClassCoachService).removeCoach(4L, 12L, CALLER);
        assertThat(result).contains("Coach 12").contains("class 4");
    }
}