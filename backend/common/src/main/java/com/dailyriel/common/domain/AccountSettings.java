package com.dailyriel.common.domain;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import static lombok.AccessLevel.PROTECTED;

@Entity
@Table(name = "settings")
@Getter
@NoArgsConstructor(access = PROTECTED)
public class AccountSettings {
    @Id private Long userId;
    @Column(nullable = false) private int firstPayday = 5;
    @Column(nullable = false) private int secondPayday = 19;
    @Column(nullable = false) private long salaryPresetCents = 20_000;
    @Column(nullable = false, length = 10) private String rateMode = "MANUAL";
    private Integer manualKhrPerUsd;

    public AccountSettings(long userId) { this.userId = userId; }

    public void update(int dayA, int dayB, long salaryCents, int rate) {
        firstPayday = Math.min(dayA, dayB);
        secondPayday = Math.max(dayA, dayB);
        salaryPresetCents = salaryCents;
        manualKhrPerUsd = rate;
    }
}
