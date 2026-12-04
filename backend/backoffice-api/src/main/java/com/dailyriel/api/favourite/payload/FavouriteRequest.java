package com.dailyriel.api.favourite.payload;

import com.dailyriel.common.domain.MoneyEntry.Currency;
import jakarta.validation.constraints.*;
import java.math.BigDecimal;

public record FavouriteRequest(@NotBlank @Size(max = 100) String name, @Positive @NotNull Long categoryId,
        @Positive @NotNull @Digits(integer = 16, fraction = 2) BigDecimal amount, @NotNull Currency currency) {}
