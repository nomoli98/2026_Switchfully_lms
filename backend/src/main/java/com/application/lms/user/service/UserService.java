package com.application.lms.user.service;

import com.application.lms.user.domain.User;
import com.application.lms.user.dtos.UpdateDisplayNameRequestDto;
import com.application.lms.user.dtos.UserKeycloakDto;
import com.application.lms.user.dtos.UserResponseDto;
import com.application.lms.user.mappers.UserMapper;
import com.application.lms.user.repository.UserRepository;
import jakarta.transaction.Transactional;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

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
        if (userKeycloakDto.email() != null && !userKeycloakDto.email().equals(user.getEmail())) {
            user.changeEmail(userKeycloakDto.email());
        }
        return userMapper.toDto(user);
    }

    public UserResponseDto updateDisplayName(String keycloakId, UpdateDisplayNameRequestDto request) {
        User user = userRepository.findByKeycloakId(keycloakId)
                                  .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND,
                                                                                 "User not found"));
        user.changeDisplayName(request.displayName().trim());
        return userMapper.toDto(user);
    }

    public UserResponseDto findById(Long id){
        User user =  userRepository.findById(id).orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND,
                                                                                               "User not found"));
        return userMapper.toDto(user);
    }


}
