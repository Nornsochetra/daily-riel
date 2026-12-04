package com.dailyriel.api.auth.controller;

import com.dailyriel.api.auth.payload.*;
import com.dailyriel.api.auth.service.AuthService;
import com.dailyriel.common.annotation.ApiId;
import com.dailyriel.common.api.*;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.security.Principal;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/auth")
@Tag(name = "Authentication")
@RequiredArgsConstructor
public class AuthController extends BaseController {
    private final AuthService auth;

    @ApiId("AUTH-0100")
    @PostMapping("/login")
    @Operation(summary = "Sign in with email and password")
    public ResponseEntity<ApiResponse<TokenResponse>> login(@Valid @RequestBody LoginRequest request) {
        return ok(auth.login(request));
    }

    @ApiId("AUTH-0200")
    @PostMapping("/refresh")
    @Operation(summary = "Rotate a refresh token")
    public ResponseEntity<ApiResponse<TokenResponse>> refresh(@Valid @RequestBody RefreshTokenRequest request) {
        return ok(auth.refresh(request.refreshToken()));
    }

    @ApiId("AUTH-0300")
    @GetMapping("/me")
    @Operation(summary = "Read the signed-in user", security = @SecurityRequirement(name = "bearer"))
    public ResponseEntity<ApiResponse<UserResponse>> me(Principal principal) {
        return ok(auth.me(principal.getName()));
    }

    @ApiId("AUTH-0400")
    @PostMapping("/logout")
    @Operation(summary = "Revoke refresh access", security = @SecurityRequirement(name = "bearer"))
    public ResponseEntity<ApiResponse<EmptyJsonResponse>> logout(Principal principal) {
        auth.logout(principal.getName());
        return noContent();
    }
}
