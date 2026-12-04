package com.dailyriel.api.expense.controller;

import com.dailyriel.api.expense.payload.*;
import com.dailyriel.api.expense.service.ExpenseService;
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
@RequestMapping("/api/v1/expenses")
@Tag(name = "Expense")
@SecurityRequirement(name = "bearer")
@RequiredArgsConstructor
public class ExpenseController extends BaseController {
    public record QuickRequest(UUID requestId) {}
    private final ExpenseService expense;

    @ApiId("EXPENSE-0100") @GetMapping
    public ResponseEntity<ApiResponse<ExpenseMonth>> month(Principal principal,
            @RequestParam(required = false) @DateTimeFormat(pattern = "uuuu-MM") YearMonth month,
            @RequestParam(required = false) Long categoryId) {
        return ok(expense.month(principal.getName(), month, categoryId));
    }

    @ApiId("EXPENSE-0200") @PostMapping
    public ResponseEntity<ApiResponse<ExpenseResponse>> add(Principal principal, @Valid @RequestBody ExpenseRequest request) {
        return created(expense.create(principal.getName(), request));
    }

    @ApiId("EXPENSE-0300") @PutMapping("/{id}")
    public ResponseEntity<ApiResponse<ExpenseResponse>> edit(Principal principal, @PathVariable long id, @Valid @RequestBody ExpenseRequest request) {
        return ok(expense.update(principal.getName(), id, request));
    }

    @ApiId("EXPENSE-0400") @DeleteMapping("/{id}")
    public ResponseEntity<ApiResponse<EmptyJsonResponse>> delete(Principal principal, @PathVariable long id) {
        expense.delete(principal.getName(), id);
        return noContent();
    }

    @ApiId("EXPENSE-0500") @PostMapping("/from-favourite/{favouriteId}")
    public ResponseEntity<ApiResponse<ExpenseResponse>> recordFavourite(Principal principal, @PathVariable long favouriteId, @RequestBody QuickRequest request) {
        return created(expense.recordFavourite(principal.getName(), favouriteId, request.requestId()));
    }

    @ApiId("EXPENSE-0600") @PostMapping("/{id}/restore")
    public ResponseEntity<ApiResponse<ExpenseResponse>> restore(Principal principal, @PathVariable long id) {
        return ok(expense.restore(principal.getName(), id));
    }
}
