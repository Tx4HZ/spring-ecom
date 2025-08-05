package com.example.auth_service;

import com.example.auth_service.config.JwtConfig;
import com.example.auth_service.dto.AuthRequest;
import com.example.auth_service.dto.RegisterRequest;
import com.example.auth_service.dto.UserCreatedEvent;
import com.example.auth_service.entity.EmailConfirmationTokenEntity;
import com.example.auth_service.entity.RefreshTokenEntity;
import com.example.auth_service.entity.UserEntity;
import com.example.auth_service.model.Role;
import com.example.auth_service.repository.EmailConfirmationTokenRepository;
import com.example.auth_service.repository.RefreshTokenRepository;
import com.example.auth_service.repository.UserRepository;
import com.example.auth_service.service.AuthService;
import com.example.auth_service.service.JwtService;
import com.example.auth_service.service.KafkaProducerService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.time.Instant;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
public class AuthServiceTest {

    @Mock private UserRepository userRepository;
    @Mock private RefreshTokenRepository refreshTokenRepository;
    @Mock private EmailConfirmationTokenRepository emailTokenRepository;
    @Mock private JwtService jwtService;
    @Mock private JwtConfig config;
    @Mock private PasswordEncoder passwordEncoder;
    @Mock private KafkaProducerService kafkaProducerService;

    @InjectMocks
    private AuthService authService;

    private final UUID userId = UUID.randomUUID();
    private final String email = "user@email.com";
    private final String password = "123456";

    private UserEntity user;

    @BeforeEach
    void setup() {
        user = UserEntity.builder()
                .id(userId)
                .email(email)
                .password("encoded")
                .roles(Set.of(Role.ROLE_USER))
                .enabled(true)
                .emailConfirmed(true)
                .build();
    }

    @Test
    void login_shouldReturnTokens_whenValid() {
        when(userRepository.findByEmail(email)).thenReturn(Optional.of(user));
        when(passwordEncoder.matches(password, "encoded")).thenReturn(true);
        when(jwtService.generateAccessToken(userId, email, Set.of(Role.ROLE_USER))).thenReturn("access");
        when(jwtService.generateRefreshToken(userId)).thenReturn("refresh");
        when(config.getRefreshExpiration()).thenReturn(3600000L);

        var response = authService.login(new AuthRequest(email, password));

        assertEquals("access", response.getAccessToken());
        assertEquals("refresh", response.getRefreshToken());
    }

    @Test
    void login_shouldFail_whenUserNotFound() {
        when(userRepository.findByEmail(email)).thenReturn(Optional.empty());
        assertThrows(RuntimeException.class, () -> authService.login(new AuthRequest(email, password)));
    }

    @Test
    void register_shouldFail_whenEmailExists() {
        when(userRepository.existsByEmail(email)).thenReturn(true);
        assertThrows(RuntimeException.class, () -> authService.register(new RegisterRequest(email, password)));
    }

    @Test
    void confirmEmail_shouldSucceed() {
        var token = UUID.randomUUID().toString();
        var emailToken = EmailConfirmationTokenEntity.builder()
                .token(token)
                .user(user)
                .expiryDate(Instant.now().plusSeconds(3600))
                .build();

        when(emailTokenRepository.findByToken(token)).thenReturn(Optional.of(emailToken));
        when(jwtService.generateAccessToken(any(), any(), any())).thenReturn("access");
        when(jwtService.generateRefreshToken(any())).thenReturn("refresh");

        var response = authService.confirmEmail(token);

        assertEquals("access", response.getAccessToken());
        assertEquals("refresh", response.getRefreshToken());

        verify(userRepository).save(user);
        verify(emailTokenRepository).delete(emailToken);
        verify(kafkaProducerService).sendUserCreated(any(UserCreatedEvent.class));
    }

    @Test
    void confirmEmail_shouldFail_whenExpired() {
        var token = "expired";
        var expired = EmailConfirmationTokenEntity.builder()
                .token(token)
                .user(user)
                .expiryDate(Instant.now().minusSeconds(1))
                .build();

        when(emailTokenRepository.findByToken(token)).thenReturn(Optional.of(expired));

        assertThrows(RuntimeException.class, () -> authService.confirmEmail(token));
        verify(emailTokenRepository).delete(expired);
    }

    @Test
    void refreshToken_shouldReturnNewTokens_whenValid() {
        var old = RefreshTokenEntity.builder()
                .token("refresh123")
                .user(user)
                .expiryDate(Instant.now().plusSeconds(300))
                .build();

        when(refreshTokenRepository.findByToken("refresh123")).thenReturn(Optional.of(old));
        when(jwtService.generateAccessToken(any(), any(), any())).thenReturn("access");
        when(jwtService.generateRefreshToken(any())).thenReturn("refresh");

        var response = authService.refreshToken("refresh123");

        assertEquals("access", response.getAccessToken());
        assertEquals("refresh", response.getRefreshToken());
        verify(refreshTokenRepository).delete(old);
    }

    @Test
    void refreshToken_shouldFail_whenTokenNotFound() {
        when(refreshTokenRepository.findByToken("bad")).thenReturn(Optional.empty());
        assertThrows(RuntimeException.class, () -> authService.refreshToken("bad"));
    }

    @Test
    void logout_shouldDeleteToken() {
        var token = "logout123";
        var refresh = RefreshTokenEntity.builder()
                .token(token)
                .user(user)
                .expiryDate(Instant.now().plusSeconds(100))
                .build();

        when(refreshTokenRepository.findByToken(token)).thenReturn(Optional.of(refresh));
        authService.logout(token);

        verify(refreshTokenRepository).delete(refresh);
    }

    @Test
    void logout_shouldFail_whenTokenNotFound() {
        when(refreshTokenRepository.findByToken("missing")).thenReturn(Optional.empty());
        assertThrows(RuntimeException.class, () -> authService.logout("missing"));
    }
}
