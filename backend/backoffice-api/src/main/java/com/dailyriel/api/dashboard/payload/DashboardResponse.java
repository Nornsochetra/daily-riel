package com.dailyriel.api.dashboard.payload;

import java.time.LocalDate;
import java.util.List;

public record DashboardResponse(LocalDate date, Month month, Period period, boolean paydayReminder, List<Day> days) {
    public record Month(String incomeCents, String expenseCents, String balanceCents) {}
    public record Period(LocalDate start, LocalDate end, LocalDate nextPayday, int daysLeft,
            String incomeCents, String expenseCents, String startingCents, String savedCents,
            String returnedCents, String netLoanCents, String remainingCents, String poolCents,
            String limitCents, String spentTodayCents, String leftTodayCents, String approxKhr,
            String overBudgetCents, boolean nearLimit, boolean needsIncome, String manualOpeningTodayCents) {}
    public record Day(LocalDate date, String limitCents, String spentCents) {}
}
