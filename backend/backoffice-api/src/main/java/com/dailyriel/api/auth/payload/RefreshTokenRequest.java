package com.dailyriel.api.auth.payload;

import jakarta.validation.constraints.*;

public record RefreshTokenRequest(@NotBlank @Size(max = 8192) String refreshToken) {}
