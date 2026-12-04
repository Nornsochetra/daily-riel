package com.dailyriel.api.dashboard.payload;

import com.dailyriel.common.domain.Category.Kind;
import com.dailyriel.common.domain.MoneyEntry.Currency;
import jakarta.validation.constraints.*;
import java.math.BigDecimal;
import java.time.LocalDate;

public record EntryPreview(@NotNull Kind kind,@Positive Long id,@NotNull LocalDate date,
        @NotNull @Positive @Digits(integer=16,fraction=2) BigDecimal amount,@NotNull Currency currency) {
    public record Result(String beforeCents,String afterCents) {}
}
