package com.dailyriel.api.ledger;

import com.dailyriel.common.domain.Category;
import com.dailyriel.common.domain.MoneyEntry;
import java.math.*;
import java.util.*;
import java.util.stream.Collectors;

public record MonthTotals(String totalUsdCents, List<CategoryTotal> byCategory) {
    public record CategoryTotal(long categoryId, String name, String totalUsdCents, int percent) {}

    public static MonthTotals from(List<? extends MoneyEntry> entries) {
        Map<Category, BigInteger> grouped = entries.stream().collect(Collectors.groupingBy(MoneyEntry::getCategory,
                Collectors.reducing(BigInteger.ZERO, e -> BigInteger.valueOf(e.getAmountUsdCents()), BigInteger::add)));
        var total = grouped.values().stream().reduce(BigInteger.ZERO, BigInteger::add);
        var breakdown = grouped.entrySet().stream().sorted(Map.Entry.<Category, BigInteger>comparingByValue().reversed()
                .thenComparingInt(e -> e.getKey().getSortOrder())).map(e -> {
                    int percent = total.signum() == 0 ? 0 : new BigDecimal(e.getValue()).movePointRight(2)
                            .divide(new BigDecimal(total), 0, RoundingMode.HALF_UP).intValueExact();
                    return new CategoryTotal(e.getKey().getId(), e.getKey().getName(), e.getValue().toString(), percent);
                }).toList();
        return new MonthTotals(total.toString(), breakdown);
    }
}
