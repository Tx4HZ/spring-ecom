package com.example.auth_service.controller;

import com.example.auth_service.dto.AuthRequest;
import com.example.auth_service.dto.AuthResponse;
import com.example.auth_service.dto.RefreshRequest;
import com.example.auth_service.dto.RegisterRequest;
import com.example.auth_service.repository.RefreshTokenRepository;
import com.example.auth_service.service.AuthService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/auth")
public class AuthController {

    private final AuthService authService;

    public AuthController(AuthService authService) {
        this.authService = authService;
    }

    @Operation(summary = "Регистрация нового пользователя", description = "Создаёт нового пользователя по email и паролю. После регистрации необходимо подтвердить email.")
    @ApiResponse(responseCode = "200", description = "Регистрация успешна")
    @PostMapping("/register")
    public ResponseEntity<AuthResponse> register(@RequestBody RegisterRequest request) {
        return ResponseEntity.ok(authService.register(request));
    }

    @Operation(summary = "Аутентификация", description = "Авторизация пользователя и получение JWT токенов.")
    @ApiResponse(responseCode = "200", description = "Вход выполнен")
    @PostMapping("/login")
    public ResponseEntity<AuthResponse> login(@RequestBody AuthRequest request) {
        return ResponseEntity.ok(authService.login(request));
    }

    @Operation(summary = "Выход пользователя", description = "Удаляет refresh токен, деавторизует пользователя.")
    @ApiResponse(responseCode = "204", description = "Выход выполнен")
    @PostMapping("/logout")
    public ResponseEntity<Void> logout(@RequestBody RefreshRequest request) {
        authService.logout(request.getRefreshToken());
        return ResponseEntity.noContent().build(); // HTTP 204
    }

    @Operation(summary = "Подтверждение email", description = "Подтверждает email по токену, выданному при регистрации.")
    @ApiResponse(responseCode = "200", description = "Email подтверждён. Возвращаются JWT токены.")
    @GetMapping("/confirm")
    public ResponseEntity<AuthResponse> confirmEmail(@RequestParam String token) {
        return ResponseEntity.ok(authService.confirmEmail(token));
    }


    @Operation(summary = "Обновление access токена", description = "Обновляет access токен по refresh токену.")
    @PostMapping("/refresh")
    public ResponseEntity<AuthResponse> refresh(@RequestBody RefreshRequest request) {
        return ResponseEntity.ok(authService.refreshToken(request.getRefreshToken()));
    }
}
