package com.dailyriel.api.backup.service;

import com.dailyriel.common.domain.Category.Kind;
import com.dailyriel.common.domain.MoneyEntry.Currency;
import java.math.*;
import java.time.LocalDate;
import java.util.*;

record PrototypeBackup(LocalDate exportedAt, int schema, int firstPayday, int secondPayday, long salary, int rate,
        Map<Kind, LinkedHashMap<String, Boolean>> categories, List<Shortcut> favourites,
        List<Row> incomes, List<Row> expenses, Map<String, Integer> deferred, Map<String, Integer> legacy,
        List<ImportedMovements> movements) {
    record Row(String id, LocalDate date, String category, BigDecimal amount, Currency currency,
               int rate, long usdCents, String note) {}
    record Shortcut(String id, String name, String category, BigDecimal amount, Currency currency) {}

    Map<String, Integer> counts() {
        return Map.of("incomeCategories", categories.get(Kind.INCOME).size(), "expenseCategories", categories.get(Kind.EXPENSE).size(),
                "favourites", favourites.size(), "incomes", incomes.size(), "expenses", expenses.size(),
                "startingMoney", deferred.get("startingMoney"));
    }
    static String total(List<Row> rows) {
        return rows.stream().map(r -> BigInteger.valueOf(r.usdCents())).reduce(BigInteger.ZERO, BigInteger::add).toString();
    }
}
