package com.application.lms.user.mappers;

import com.application.lms.user.domain.User;
import com.application.lms.user.dtos.UserKeycloakDto;
import com.application.lms.user.dtos.UserResponseDto;
import org.springframework.stereotype.Component;

@Component
public class UserMapper {

    public User toDomain(UserKeycloakDto userKeycloakDto) {
        return new User(userKeycloakDto.keycloakId(), userKeycloakDto.email(), userKeycloakDto.displayName());
    }

    public UserResponseDto toDto(User user) {
        return new UserResponseDto(user.getId(), user.getEmail(), user.getDisplayName());
    }

}
