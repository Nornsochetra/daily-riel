package com.dailyriel.api.auth.payload;

public record TokenResponse(String accessToken, String refreshToken, String tokenType) {}
