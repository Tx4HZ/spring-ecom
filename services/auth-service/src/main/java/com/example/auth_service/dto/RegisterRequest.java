package com.example.auth_service.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Schema(description = "Запрос на регистрацию пользователя")
@Data
@NoArgsConstructor
@AllArgsConstructor
public class RegisterRequest {

    @Schema(description = "Email", example = "user@example.com", required = true)
    private String email;

    @Schema(description = "Пароль", example = "password123", required = true)
    private String password;
}
