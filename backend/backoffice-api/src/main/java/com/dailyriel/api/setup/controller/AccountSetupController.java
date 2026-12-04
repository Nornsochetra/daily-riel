package com.dailyriel.api.setup.controller;

import com.dailyriel.api.setup.payload.*;
import com.dailyriel.api.setup.service.AccountSetupService;
import com.dailyriel.common.annotation.ApiId;
import com.dailyriel.common.api.*;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.security.Principal;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1")
@Tag(name = "Account setup")
@SecurityRequirement(name = "bearer")
@RequiredArgsConstructor
public class AccountSetupController extends BaseController {
    private final AccountSetupService setup;

    @ApiId("SETTINGS-0100")
    @GetMapping("/settings")
    public ResponseEntity<ApiResponse<SettingsResponse>> settings(Principal principal) {
        return ok(setup.settings(principal.getName()));
    }

    @ApiId("SETTINGS-0200")
    @PutMapping("/settings")
    public ResponseEntity<ApiResponse<SettingsResponse>> update(Principal principal, @Valid @RequestBody SettingsRequest request) {
        return ok(setup.update(principal.getName(), request));
    }

    @ApiId("CATEGORIES-0100")
    @GetMapping("/categories")
    public ResponseEntity<ApiResponse<List<CategoryResponse>>> categories(Principal principal) {
        return ok(setup.categories(principal.getName()));
    }
}
