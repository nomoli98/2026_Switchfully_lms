package com.application.lms.user.service;

import com.application.lms.user.domain.User;
import com.application.lms.user.dtos.UpdateDisplayNameRequestDto;
import com.application.lms.user.dtos.UserKeycloakDto;
import com.application.lms.user.dtos.UserResponseDto;
import com.application.lms.user.mappers.UserMapper;
import com.application.lms.user.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.web.server.ResponseStatusException;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class UserServiceTest {

    @Mock
    private UserRepository userRepository;

    private UserService userService;

    private final UserKeycloakDto anna = new UserKeycloakDto("kc-anna", "anna@example.com", "Anna");

    @BeforeEach
    void setUp() {
        userService = new UserService(userRepository, new UserMapper());
    }

    @Test
    void getOrCreateCurrentUser_whenUnknown_createsUser() {
        when(userRepository.findByKeycloakId("kc-anna")).thenReturn(Optional.empty());
        when(userRepository.save(any(User.class))).thenAnswer(invocation -> invocation.getArgument(0));

        UserResponseDto result = userService.getOrCreateUser(anna);

        verify(userRepository).save(any(User.class));
        assertThat(result.email()).isEqualTo("anna@example.com");
        assertThat(result.displayName()).isEqualTo("Anna");
    }

    @Test
    void getOrCreateCurrentUser_whenKnown_doesNotCreateAgain() {
        User existing = new User("kc-anna", "anna@example.com", "Anna");
        when(userRepository.findByKeycloakId("kc-anna")).thenReturn(Optional.of(existing));

        UserResponseDto result = userService.getOrCreateUser(anna);

        verify(userRepository, never()).save(any());
        assertThat(result.displayName()).isEqualTo("Anna");
    }

    @Test
    void getOrCreateUser_whenKeycloakSendsNoEmail_keepsTheStoredEmail() {
        User existing = new User("kc-anna", "anna@example.com", "Anna");
        when(userRepository.findByKeycloakId("kc-anna")).thenReturn(Optional.of(existing));

        UserResponseDto result = userService.getOrCreateUser(new UserKeycloakDto("kc-anna", null, "Anna"));

        assertThat(result.email()).isEqualTo("anna@example.com");
        assertThat(existing.getEmail()).isEqualTo("anna@example.com");
    }

    @Test
    void getOrCreateUser_whenEmailChangedInKeycloak_updatesStoredEmail() {
        User existing = new User("kc-anna", "old@example.com", "Anna");
        when(userRepository.findByKeycloakId("kc-anna")).thenReturn(Optional.of(existing));

        UserResponseDto result = userService.getOrCreateUser(anna);

        assertThat(result.email()).isEqualTo("anna@example.com");
    }

    @Test
    void updateDisplayName_updatesTheUser() {
        User existing = new User("kc-anna", "anna@example.com", "Anna");
        when(userRepository.findByKeycloakId("kc-anna")).thenReturn(Optional.of(existing));

        UserResponseDto result = userService.updateDisplayName("kc-anna", new UpdateDisplayNameRequestDto("  Anna B  "));

        assertThat(result.displayName()).isEqualTo("Anna B");
    }

    @Test
    void updateDisplayName_whenUserUnknown_throwsNotFound() {
        when(userRepository.findByKeycloakId("kc-unknown")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> userService.updateDisplayName("kc-unknown", new UpdateDisplayNameRequestDto("Anna")))
                .isInstanceOf(ResponseStatusException.class);
    }
}