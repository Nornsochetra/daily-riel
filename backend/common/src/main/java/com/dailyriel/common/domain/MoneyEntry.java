package com.dailyriel.common.domain;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.UUID;
import lombok.Getter;
import lombok.NoArgsConstructor;
import static lombok.AccessLevel.PROTECTED;

@MappedSuperclass
@Getter
@NoArgsConstructor(access = PROTECTED)
public abstract class MoneyEntry extends BaseEntity {
    public enum Currency { USD, KHR }

    @Id @GeneratedValue(strategy = GenerationType.IDENTITY) private Long id;
    @Column(nullable = false) private Long userId;
    @ManyToOne(fetch = FetchType.LAZY, optional = false) private Category category;
    @Column(nullable = false, precision = 18, scale = 2) private BigDecimal amount;
    @Enumerated(EnumType.STRING) @Column(nullable = false, length = 3) private Currency currency;
    @Column(nullable = false, updatable = false) private int khrPerUsd;
    @Column(nullable = false) private long amountUsdCents;
    @Column(nullable = false, length = 500) private String note;
    private UUID requestId;
    @Column(nullable = false) private boolean deleted;

    protected MoneyEntry(long userId, int rate, UUID requestId) {
        this.userId = userId;
        this.khrPerUsd = rate;
        this.requestId = requestId;
    }

    protected void reviseAmount(Category category, BigDecimal amount, Currency currency, String note) {
        this.category = category;
        this.amount = amount;
        this.currency = currency;
        this.note = note == null || note.strip().equalsIgnoreCase(category.getName()) ? "" : note.strip();
        this.amountUsdCents = usdCents(amount, currency, khrPerUsd);
    }

    public static long usdCents(BigDecimal amount, Currency currency, int rate) {
        var cents = amount.movePointRight(2);
        return (currency == Currency.USD ? cents :
                cents.divide(BigDecimal.valueOf(rate), 0, RoundingMode.HALF_UP)).longValueExact();
    }

    public void markDeleted(boolean deleted) { this.deleted = deleted; }
}
