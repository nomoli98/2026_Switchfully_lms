package com.application.lms.user.service;

import com.application.lms.user.domain.User;
import com.application.lms.user.dtos.UserKeycloakDto;
import com.application.lms.user.dtos.UserResponseDto;
import com.application.lms.user.mappers.UserMapper;
import com.application.lms.user.repository.UserRepository;
import jakarta.transaction.Transactional;
import org.springframework.stereotype.Service;

@Service
@Transactional
public class UserService {

    private final UserRepository userRepository;
    private final UserMapper userMapper;

    public UserService(UserRepository userRepository, UserMapper userMapper) {
        this.userRepository = userRepository;
        this.userMapper = userMapper;
    }

    public UserResponseDto getOrCreateUser(UserKeycloakDto userKeycloakDto) {
        User user = userRepository.findByKeycloakId(userKeycloakDto.keycloakId())
                .orElseGet(() -> userRepository.save(userMapper.toDomain(userKeycloakDto)));
        return userMapper.toDto(user);
    }
}
