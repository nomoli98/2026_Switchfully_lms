package com.application.lms.classEnrollment.mcp;

import com.application.lms.classEnrollment.dtos.ClassEnrollmentResponseDto;
import com.application.lms.classEnrollment.service.ClassEnrollmentService;
import com.application.lms.config.CurrentUser;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDate;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ClassEnrollmentToolsTest {

    @Mock
    ClassEnrollmentService classEnrollmentService;
    @Mock
    CurrentUser currentUser;
    @InjectMocks
    ClassEnrollmentTools tools;

    @Test
    void enrollMeInClass_usesLoggedInStudent() {
        when(currentUser.keycloakId()).thenReturn("student-123");
        ClassEnrollmentResponseDto dto = new ClassEnrollmentResponseDto(1L, 5L, null, LocalDate.of(2026, 12, 14), null);
        when(classEnrollmentService.enrollStudent("student-123", 7L)).thenReturn(dto);

        assertThat(tools.enrollMeInClass(7L)).isEqualTo(dto);
    }

    @Test
    void getMyClassEnrollment_returnsNullWhenNotEnrolled() {
        when(currentUser.keycloakId()).thenReturn("student-123");
        when(classEnrollmentService.getCurrentEnrollment("student-123")).thenReturn(Optional.empty());

        assertThat(tools.getMyClassEnrollment()).isNull();
    }
}