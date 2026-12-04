package com.dailyriel.common.utils;

import java.time.*;

public final class DateTimeUtils {
    public static final ZoneId APP_ZONE = ZoneId.of("Asia/Phnom_Penh");

    private DateTimeUtils() {}

    public static LocalDate todayInCambodia() {
        return LocalDate.now(APP_ZONE);
    }

    public static Instant toInstant(LocalDate date, LocalTime time) {
        return date.atTime(time).atZone(APP_ZONE).toInstant();
    }
}
