package com.example.auth_service.service;

import com.example.auth_service.config.JwtConfig;
import com.example.auth_service.dto.AuthRequest;
import com.example.auth_service.dto.AuthResponse;
import com.example.auth_service.dto.RegisterRequest;
import com.example.auth_service.dto.UserCreatedEvent;
import com.example.auth_service.entity.EmailConfirmationTokenEntity;
import com.example.auth_service.entity.RefreshTokenEntity;
import com.example.auth_service.entity.UserEntity;
import com.example.auth_service.exception.EmailAlreadyExistsException;
import com.example.auth_service.exception.EmailNotConfirmedException;
import com.example.auth_service.exception.InvalidCredentialsException;
import com.example.auth_service.exception.TokenExpiredException;
import com.example.auth_service.model.Role;
import com.example.auth_service.repository.EmailConfirmationTokenRepository;
import com.example.auth_service.repository.RefreshTokenRepository;
import com.example.auth_service.repository.UserRepository;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.time.Instant;
import java.util.Collections;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
public class AuthService {

    private final UserRepository userRepository;
    private final RefreshTokenRepository refreshTokenRepository;
    private final EmailConfirmationTokenRepository emailTokenRepository;
    private final JwtConfig config;
    private final JwtService jwtService;
    private final PasswordEncoder passwordEncoder;
    private final KafkaProducerService kafkaProducerService;

    public AuthService(
            UserRepository userRepository,
            JwtService jwtService,
            PasswordEncoder passwordEncoder,
            KafkaProducerService kafkaProducerService,
            RefreshTokenRepository refreshTokenRepository,
            JwtConfig config,
            EmailConfirmationTokenRepository emailTokenRepository
    ) {
        this.userRepository = userRepository;
        this.jwtService = jwtService;
        this.passwordEncoder = passwordEncoder;
        this.kafkaProducerService = kafkaProducerService;
        this.refreshTokenRepository = refreshTokenRepository;
        this.config = config;
        this.emailTokenRepository = emailTokenRepository;
    }

    public AuthResponse register(RegisterRequest request) {
        if (userRepository.existsByEmail(request.getEmail())) {
            throw new EmailAlreadyExistsException("Email already in use");
        }

        var user = UserEntity.builder()
                .email(request.getEmail())
                .password(passwordEncoder.encode(request.getPassword()))
                .roles(Collections.singleton(Role.ROLE_USER))
                .enabled(true)
                .emailConfirmed(false) // заглушка — позже сделаем подтверждение
                .build();


        user = userRepository.save(user);
        String emailToken = generateAndSaveEmailToken(user);
        System.out.println("[EMAIL TEST] Confirmation link: http://localhost:8081/auth/confirm?token=" + emailToken);

        return new AuthResponse(null, null);
    }

    public AuthResponse confirmEmail(String token) {
        var emailToken = emailTokenRepository.findByToken(token)
                .orElseThrow(() -> new TokenExpiredException("Invalid confirmation token"));

        if (emailToken.getExpiryDate().isBefore(Instant.now())) {
            emailTokenRepository.delete(emailToken);
            throw new TokenExpiredException("Confirmation token expired");
        }

        var user = emailToken.getUser();
        user.setEmailConfirmed(true);
        userRepository.save(user);

        emailTokenRepository.delete(emailToken);

        kafkaProducerService.sendUserCreated(
                new UserCreatedEvent(
                        user.getId(),
                        user.getEmail(),
                        user.getRoles().stream().map(Enum::name).collect(Collectors.toSet())
                )
        );

        var accessToken = jwtService.generateAccessToken(user.getId(), user.getEmail(), user.getRoles());
        var refreshToken = createAndSaveRefreshToken(user);

        return new AuthResponse(accessToken, refreshToken);
    }


    public AuthResponse login(AuthRequest request) {
        var user = userRepository.findByEmail(request.getEmail())
                .orElseThrow(() -> new InvalidCredentialsException("Invalid credentials"));

        if (!user.isEnabled() || !user.isEmailConfirmed()) {
            throw new EmailNotConfirmedException("Email not confirmed");
        }

        if (!passwordEncoder.matches(request.getPassword(), user.getPassword())) {
            throw new InvalidCredentialsException("Invalid credentials");
        }

        var accessToken = jwtService.generateAccessToken(user.getId(), user.getEmail(), user.getRoles());
        var refreshToken = createAndSaveRefreshToken(user);

        return new AuthResponse(accessToken, refreshToken);
    }

    public AuthResponse refreshToken(String token) {
        var refresh = refreshTokenRepository.findByToken(token)
                .orElseThrow(() -> new InvalidCredentialsException("Invalid refresh token"));

        if (refresh.getExpiryDate().isBefore(Instant.now())) {
            refreshTokenRepository.delete(refresh);
            throw new TokenExpiredException("Refresh token expired");
        }

        var user = refresh.getUser();

        var accessToken = jwtService.generateAccessToken(user.getId(), user.getEmail(), user.getRoles());
        var newRefreshToken = createAndSaveRefreshToken(user);

        refreshTokenRepository.delete(refresh);

        return new AuthResponse(accessToken, newRefreshToken);
    }

    public void logout(String token) {
        refreshTokenRepository.findByToken(token)
                .map(refresh -> {
                    refreshTokenRepository.delete(refresh);
                    return "You logged out";
                })
                .orElseThrow(() -> new InvalidCredentialsException("Invalid refresh token"));
    }

    private String createAndSaveRefreshToken(UserEntity user) {
        String token = jwtService.generateRefreshToken(user.getId());

        var refresh = RefreshTokenEntity.builder()
                .token(token)
                .user(user)
                .expiryDate(Instant.now().plusMillis(config.getRefreshExpiration()))
                .build();

        refreshTokenRepository.save(refresh);
        return token;
    }

    private String generateAndSaveEmailToken(UserEntity user) {
        String token = UUID.randomUUID().toString();

        var entity = EmailConfirmationTokenEntity.builder()
                .user(user)
                .token(token)
                .expiryDate(Instant.now().plus(Duration.ofDays(1)))
                .build();

        emailTokenRepository.save(entity);
        return token;
    }
}
