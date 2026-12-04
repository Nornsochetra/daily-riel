package com.dailyriel.api.dashboard.controller;

import com.dailyriel.api.dashboard.payload.DashboardResponse;
import com.dailyriel.api.dashboard.payload.EntryPreview;
import com.dailyriel.api.dashboard.service.DashboardService;
import com.dailyriel.common.annotation.ApiId;
import com.dailyriel.common.api.*;
import com.dailyriel.common.utils.DateTimeUtils;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import java.security.Principal;
import java.time.LocalDate;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1")
@Tag(name = "Budget dashboard")
@SecurityRequirement(name = "bearer")
@RequiredArgsConstructor
public class DashboardController extends BaseController {
    private final DashboardService dashboard;

    @ApiId("DASH-0100") @GetMapping("/dashboard")
    public ResponseEntity<ApiResponse<DashboardResponse>> dashboard(Principal user) {
        return ok(dashboard.snapshot(user.getName(), DateTimeUtils.todayInCambodia()));
    }
    @ApiId("PERIOD-0100") @GetMapping("/periods/current")
    public ResponseEntity<ApiResponse<DashboardResponse.Period>> currentPeriod(Principal user) {
        return ok(dashboard.snapshot(user.getName(), DateTimeUtils.todayInCambodia()).period());
    }
    public record StartingMoney(@NotNull LocalDate date,@NotNull @Min(0) @Max(9007199254740991L) Long amountCents) {}
    @ApiId("DASH-0200") @PostMapping("/dashboard/preview")
    public ResponseEntity<ApiResponse<EntryPreview.Result>> preview(Principal user,
            @RequestBody @Valid EntryPreview change) {
        return ok(dashboard.preview(user.getName(),change,DateTimeUtils.todayInCambodia()));
    }
    @ApiId("PERIOD-0200") @PutMapping("/periods/current/starting-money")
    public ResponseEntity<ApiResponse<EmptyJsonResponse>> startingMoney(Principal user,@RequestBody @Valid StartingMoney request) {
        dashboard.setStartingMoney(user.getName(),request.date(),request.amountCents());
        return noContent();
    }
}
