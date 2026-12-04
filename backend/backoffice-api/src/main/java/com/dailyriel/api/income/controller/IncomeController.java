package com.dailyriel.api.income.controller;

import com.dailyriel.api.income.payload.*;
import com.dailyriel.api.income.service.IncomeService;
import com.dailyriel.common.annotation.ApiId;
import com.dailyriel.common.api.*;
import io.swagger.v3.oas.annotations.tags.Tag;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import jakarta.validation.Valid;
import java.security.Principal;
import java.time.YearMonth;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/incomes")
@Tag(name = "Income")
@SecurityRequirement(name = "bearer")
@RequiredArgsConstructor
public class IncomeController extends BaseController {
    public record SalaryRequest(UUID requestId) {}
    private final IncomeService income;

    @ApiId("INCOME-0100") @GetMapping
    public ResponseEntity<ApiResponse<IncomeMonth>> month(Principal principal,
            @RequestParam(required = false) @DateTimeFormat(pattern = "uuuu-MM") YearMonth month,
            @RequestParam(required = false) Long categoryId) {
        return ok(income.month(principal.getName(), month, categoryId));
    }

    @ApiId("INCOME-0200") @PostMapping
    public ResponseEntity<ApiResponse<IncomeResponse>> add(Principal principal, @Valid @RequestBody IncomeRequest request) {
        return created(income.create(principal.getName(), request));
    }

    @ApiId("INCOME-0300") @PutMapping("/{id}")
    public ResponseEntity<ApiResponse<IncomeResponse>> edit(Principal principal, @PathVariable long id, @Valid @RequestBody IncomeRequest request) {
        return ok(income.update(principal.getName(), id, request));
    }

    @ApiId("INCOME-0400") @DeleteMapping("/{id}")
    public ResponseEntity<ApiResponse<EmptyJsonResponse>> delete(Principal principal, @PathVariable long id) {
        income.delete(principal.getName(), id);
        return noContent();
    }

    @ApiId("INCOME-0500") @PostMapping("/salary")
    public ResponseEntity<ApiResponse<IncomeResponse>> salary(Principal principal, @RequestBody SalaryRequest request) {
        return created(income.salary(principal.getName(), request.requestId()));
    }

    @ApiId("INCOME-0600") @PostMapping("/{id}/restore")
    public ResponseEntity<ApiResponse<IncomeResponse>> restore(Principal principal, @PathVariable long id) {
        return ok(income.restore(principal.getName(), id));
    }
}
