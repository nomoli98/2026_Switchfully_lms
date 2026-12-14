package com.application.lms.exception;

import com.application.lms.exception.notFound.NotFoundException;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.mock.http.MockHttpInputMessage;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.web.HttpRequestMethodNotSupportedException;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class GlobalExceptionHandlerIntegrationTest {

    private final GlobalExceptionHandler handler = new GlobalExceptionHandler();

    @Test
    void notFound_returns404WithItsMessage() {
        ProblemDetail problem = handler.handleNotFound(new NotFoundException("Course 42 not found"));

        assertThat(problem.getStatus()).isEqualTo(404);
        assertThat(problem.getDetail()).isEqualTo("Course 42 not found");
    }

    @Test
    void conflict_returns409WithItsMessage() {
        ProblemDetail problem = handler.handleConflict(new ConflictException("Email already registered"));

        assertThat(problem.getStatus()).isEqualTo(409);
        assertThat(problem.getDetail()).isEqualTo("Email already registered");
    }

    @Test
    void illegalArgument_returns400WithItsMessage() {
        ProblemDetail problem = handler.handleIllegalArgument(new IllegalArgumentException("Position must be positive"));

        assertThat(problem.getStatus()).isEqualTo(400);
        assertThat(problem.getDetail()).isEqualTo("Position must be positive");
    }

    @Test
    void accessDenied_returns403WithoutInternalReason() {
        ProblemDetail problem = handler.handleAccessDenied(new AccessDeniedException("Missing authority coach"));

        assertThat(problem.getStatus()).isEqualTo(403);
        assertThat(problem.getDetail()).isEqualTo(GlobalExceptionHandler.ACCESS_DENIED_MESSAGE);
    }

    @Test
    void unreadableBody_returns400WithGenericMessage() {
        HttpMessageNotReadableException exception =
                new HttpMessageNotReadableException("JSON parse error", new MockHttpInputMessage(new byte[0]));

        ProblemDetail problem = handler.handleUnreadableRequestBody(exception);

        assertThat(problem.getStatus()).isEqualTo(400);
        assertThat(problem.getDetail()).isEqualTo(GlobalExceptionHandler.UNREADABLE_BODY_MESSAGE);
    }

    @Test
    void typeMismatch_returns400NamingTheParameter() {
        MethodArgumentTypeMismatchException exception = mock(MethodArgumentTypeMismatchException.class);
        when(exception.getValue()).thenReturn("abc");
        when(exception.getName()).thenReturn("id");

        ProblemDetail problem = handler.handleTypeMismatch(exception);

        assertThat(problem.getStatus()).isEqualTo(400);
        assertThat(problem.getDetail()).isEqualTo("Invalid value 'abc' for parameter 'id'");
    }

    @Test
    void springErrorResponse_keepsItsStatusAndHeaders() {
        HttpRequestMethodNotSupportedException exception =
                new HttpRequestMethodNotSupportedException("POST", List.of("GET"));

        ResponseEntity<ProblemDetail> response = handler.handleOtherExceptions(exception);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.METHOD_NOT_ALLOWED);
        assertThat(response.getHeaders().getAllow()).containsExactly(org.springframework.http.HttpMethod.GET);
    }

    @Test
    void unexpectedException_returns500WithoutInternalDetails() {
        ResponseEntity<ProblemDetail> response =
                handler.handleOtherExceptions(new IllegalStateException("Database password is wrong"));

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.INTERNAL_SERVER_ERROR);
        assertThat(response.getBody().getDetail()).isEqualTo(GlobalExceptionHandler.UNEXPECTED_ERROR_MESSAGE);
    }

    @Test
    void coachDirectoryUnavailable_returns503WithoutInternalDetails() {
        ProblemDetail problem = handler.handleCoachDirectoryUnavailable(
                new CoachDirectoryUnavailableException("The Keycloak admin client secret is not configured"));

        assertThat(problem.getStatus()).isEqualTo(503);
        assertThat(problem.getDetail()).isEqualTo(GlobalExceptionHandler.COACH_DIRECTORY_UNAVAILABLE_MESSAGE);
    }
}