package com.example.auth_service.dto;

import lombok.AllArgsConstructor;
import lombok.Data;

import java.util.Set;
import java.util.UUID;

@Data
@AllArgsConstructor
public class UserCreatedEvent {
    private UUID userId;
    private String email;
    private Set<String> roles;
}
