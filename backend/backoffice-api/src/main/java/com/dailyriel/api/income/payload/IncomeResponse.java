package com.dailyriel.api.income.payload;

import com.dailyriel.common.domain.Income;
import java.time.LocalDate;

public record IncomeResponse(long id, LocalDate receivedOn, long categoryId, String categoryName, String amount,
        Income.Currency currency, int khrPerUsd, String amountUsdCents, String note) {
    public static IncomeResponse from(Income entry) {
        var category = entry.getCategory();
        return new IncomeResponse(entry.getId(), entry.getReceivedOn(), category.getId(), category.getName(),
                entry.getAmount().stripTrailingZeros().toPlainString(), entry.getCurrency(), entry.getKhrPerUsd(),
                Long.toString(entry.getAmountUsdCents()), entry.getNote());
    }
}
