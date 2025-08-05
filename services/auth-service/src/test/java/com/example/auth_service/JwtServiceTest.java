package com.example.auth_service;

import com.example.auth_service.config.JwtConfig;
import com.example.auth_service.model.Role;
import com.example.auth_service.service.JwtService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.Set;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

public class JwtServiceTest {

    private JwtService jwtService;

    @BeforeEach
    void setUp() {
        JwtConfig config = new JwtConfig();
        config.setSecret("your-very-secure-secret-key-your-very-secure");
        config.setExpiration(3600000);
        config.setRefreshExpiration(604800000);

        jwtService = new JwtService(config);
        jwtService.init();
    }

    @Test
    void generateAndValidateAccessToken() {
        UUID userId = UUID.randomUUID();
        String email = "test@example.com";

        String token = jwtService.generateAccessToken(userId, email, Set.of(Role.ROLE_USER));
        assertNotNull(token);
        assertTrue(jwtService.validate(token));
        assertEquals(email, jwtService.extractSubject(token));
    }

    @Test
    void generateAndValidateRefreshToken() {
        UUID userId = UUID.randomUUID();
        String token = jwtService.generateRefreshToken(userId);
        assertNotNull(token);
        assertTrue(jwtService.validate(token));
        assertEquals(userId.toString(), jwtService.extractSubject(token));
    }

    @Test
    void invalidTokenShouldFailValidation() {
        String invalid = "this.is.not.a.token";
        assertFalse(jwtService.validate(invalid));
    }
}
