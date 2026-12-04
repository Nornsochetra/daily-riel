package com.dailyriel.api.expense.payload;

import com.dailyriel.common.domain.Expense;
import com.dailyriel.api.ledger.MonthTotals;
import com.dailyriel.api.ledger.MonthTotals.CategoryTotal;
import java.time.YearMonth;
import java.util.*;

public record ExpenseMonth(String month, String todayUsdCents, String totalUsdCents, List<CategoryTotal> byCategory, List<ExpenseResponse> entries) {

    public static ExpenseMonth from(YearMonth month, List<Expense> entries, Long categoryFilter, String todayUsdCents) {
        var totals = MonthTotals.from(entries);
        var rows = entries.stream().filter(e -> categoryFilter == null || categoryFilter.equals(e.getCategory().getId()))
                .map(ExpenseResponse::from).toList();
        return new ExpenseMonth(month.toString(), todayUsdCents, totals.totalUsdCents(), totals.byCategory(), rows);
    }
}
