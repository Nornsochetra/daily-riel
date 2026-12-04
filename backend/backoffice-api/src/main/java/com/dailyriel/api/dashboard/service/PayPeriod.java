package com.dailyriel.api.dashboard.service;

import java.time.*;

record PayPeriod(LocalDate start, LocalDate next) {
    static PayPeriod containing(LocalDate date, int first, int second) {
        var month = YearMonth.from(date);
        if (date.getDayOfMonth() < first) return new PayPeriod(month.minusMonths(1).atDay(second),month.atDay(first));
        if (date.getDayOfMonth() < second) return new PayPeriod(month.atDay(first),month.atDay(second));
        return new PayPeriod(month.atDay(second),month.plusMonths(1).atDay(first));
    }
}
