package com.dailyriel.api.income.payload;

import com.dailyriel.common.domain.Income;
import com.dailyriel.api.ledger.MonthTotals;
import com.dailyriel.api.ledger.MonthTotals.CategoryTotal;
import java.time.YearMonth;
import java.util.*;

public record IncomeMonth(String month, String totalUsdCents, List<CategoryTotal> byCategory, List<IncomeResponse> entries) {

    public static IncomeMonth from(YearMonth month, List<Income> entries, Long categoryFilter) {
        var totals = MonthTotals.from(entries);
        var rows = entries.stream().filter(e -> categoryFilter == null || categoryFilter.equals(e.getCategory().getId()))
                .map(IncomeResponse::from).toList();
        return new IncomeMonth(month.toString(), totals.totalUsdCents(), totals.byCategory(), rows);
    }
}
