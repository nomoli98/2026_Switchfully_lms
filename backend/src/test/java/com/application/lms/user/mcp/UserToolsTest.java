package com.application.lms.user.mcp;

import com.application.lms.config.CurrentUser;
import com.application.lms.user.dtos.UpdateDisplayNameRequestDto;
import com.application.lms.user.dtos.UserKeycloakDto;
import com.application.lms.user.dtos.UserResponseDto;
import com.application.lms.user.service.UserService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.oauth2.jwt.Jwt;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class UserToolsTest {

    @Mock
    private UserService userService;

    @Mock
    private CurrentUser currentUser;

    @InjectMocks
    private UserTools tools;

    @Test
    void getMyProfile_buildsKeycloakDtoFromToken() {
        Jwt jwt = Jwt.withTokenValue("token")
                     .header("alg", "none")
                     .subject("kc-anna")
                     .claim("email", "anna@example.com")
                     .claim("display_name", "Anna")
                     .build();
        when(currentUser.jwt()).thenReturn(jwt);
        UserResponseDto profile = new UserResponseDto(1L, "anna@example.com", "Anna");
        when(userService.getOrCreateUser(new UserKeycloakDto("kc-anna", "anna@example.com", "Anna")))
                .thenReturn(profile);

        assertThat(tools.getMyProfile()).isEqualTo(profile);
    }

    @Test
    void updateMyDisplayName_usesLoggedInUser() {
        when(currentUser.keycloakId()).thenReturn("kc-anna");
        UserResponseDto updated = new UserResponseDto(1L, "anna@example.com", "Anna B.");
        when(userService.updateDisplayName("kc-anna", new UpdateDisplayNameRequestDto("Anna B.")))
                .thenReturn(updated);

        assertThat(tools.updateMyDisplayName("Anna B.")).isEqualTo(updated);
    }
}