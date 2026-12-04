package com.dailyriel.api.setup.payload;

import com.dailyriel.common.domain.AccountSettings;
import java.util.List;

public record SettingsResponse(List<Integer> paydayDays, long salaryPresetCents, String rateMode, Integer manualKhrPerUsd) {
    public static SettingsResponse from(AccountSettings settings) {
        return new SettingsResponse(List.of(settings.getFirstPayday(), settings.getSecondPayday()),
                settings.getSalaryPresetCents(), settings.getRateMode(), settings.getManualKhrPerUsd());
    }
}
