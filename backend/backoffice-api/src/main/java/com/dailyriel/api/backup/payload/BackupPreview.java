package com.dailyriel.api.backup.payload;

import java.time.LocalDate;
import java.util.*;

public record BackupPreview(UUID previewId, LocalDate exportedAt, int schemaVersion, List<Integer> paydayDays,
        long salaryPresetCents, int khrPerUsd, String incomeUsdCents, String expenseUsdCents,
        Map<String,Integer> incoming, Map<String,Long> existing, Map<String,Integer> deferred,
        Map<String,Integer> legacy, boolean replacesSource) {}
