package com.dailyriel.api.setup.payload;

import jakarta.validation.constraints.*;
import java.util.List;
import org.hibernate.validator.constraints.UniqueElements;

public record SettingsRequest(
        @NotNull @Size(min = 2, max = 2) @UniqueElements(message = "Choose two different paydays")
        List<@NotNull @Min(1) @Max(28) Integer> paydayDays,
        @NotNull @Positive @Max(9007199254740991L) Long salaryPresetCents,
        @NotNull @Positive Integer manualKhrPerUsd) {}
