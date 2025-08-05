package com.example.user_service.service;

import com.example.user_service.dto.UserDto;
import com.example.user_service.entity.Role;
import com.example.user_service.entity.User;
import com.example.user_service.repository.UserRepository;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
public class UserService {
    private final UserRepository userRepository;

    public UserService(UserRepository userRepository) {
        this.userRepository = userRepository;
    }

    public List<UserDto> getAll() {
        return userRepository.findAll().stream()
                .map(this::toDto)
                .collect(Collectors.toList());
    }

    public UserDto getById(UUID id) {
        return userRepository.findById(id).map(this::toDto).orElseThrow();
    }

    public UserDto getCurrent(UUID userId) {
        return getById(userId);
    }

    public void updateRoles(UUID id, Set<?> roles) {
        User user = userRepository.findById(id).orElseThrow();
        user.setRoles(roles.stream().map(r -> Role.valueOf(r.toString())).collect(Collectors.toSet()));
        userRepository.save(user);
    }

    public void delete(UUID id) {
        userRepository.deleteById(id);
    }

    private UserDto toDto(User user) {
        return new UserDto(user.getId(), user.getEmail(), user.getRoles());
    }
}
