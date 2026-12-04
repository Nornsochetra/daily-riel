package com.dailyriel.api.income.payload;

import com.dailyriel.common.domain.MoneyEntry.Currency;
import jakarta.validation.constraints.*;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;

public record IncomeRequest(@NotNull LocalDate receivedOn, @NotNull @Positive Long categoryId,
        @NotNull @Positive @Digits(integer = 16, fraction = 2) BigDecimal amount, @NotNull Currency currency,
        @Size(max = 500) String note, UUID requestId) {}
