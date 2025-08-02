package com.example.auth_service.repository;

import com.example.auth_service.entity.EmailConfirmationTokenEntity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;
import java.util.UUID;

public interface EmailConfirmationTokenRepository extends JpaRepository<EmailConfirmationTokenEntity, UUID> {
    Optional<EmailConfirmationTokenEntity> findByToken(String token);
}
