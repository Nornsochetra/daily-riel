package com.dailyriel.api.expense.payload;

import com.dailyriel.common.domain.Expense;
import java.time.LocalDate;

public record ExpenseResponse(long id, LocalDate spentOn, long categoryId, String categoryName, String amount,
        Expense.Currency currency, int khrPerUsd, String amountUsdCents, String note, Long favouriteId) {
    public static ExpenseResponse from(Expense entry) {
        var category = entry.getCategory();
        return new ExpenseResponse(entry.getId(), entry.getSpentOn(), category.getId(), category.getName(),
                entry.getAmount().stripTrailingZeros().toPlainString(), entry.getCurrency(), entry.getKhrPerUsd(),
                Long.toString(entry.getAmountUsdCents()), entry.getNote(), entry.getFavouriteId());
    }
}
