package com.dailyriel.common.domain;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;
import lombok.Getter;
import lombok.NoArgsConstructor;
import static lombok.AccessLevel.PROTECTED;

@Entity
@Table(name = "expenses")
@Getter
@NoArgsConstructor(access = PROTECTED)
public class Expense extends MoneyEntry {
    @Column(nullable = false) private LocalDate spentOn;
    private Long favouriteId;

    public void setFavouriteId(Long id) { favouriteId = id; }

    public Expense(long userId, int rate, UUID requestId) { super(userId, rate, requestId); }

    public void revise(Category category, LocalDate date, BigDecimal amount, Currency currency, String note) {
        this.spentOn = date;
        reviseAmount(category, amount, currency, note);
    }
}
