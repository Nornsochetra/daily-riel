package com.dailyriel.common.domain;

import jakarta.persistence.*;
import java.math.BigDecimal;
import lombok.Getter;
import lombok.NoArgsConstructor;
import static lombok.AccessLevel.PROTECTED;

@Entity
@Table(name = "favourites")
@Getter
@NoArgsConstructor(access = PROTECTED)
public class Favourite {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY) private Long id;
    @Column(nullable = false) private long userId;
    @Column(nullable = false, length = 100) private String name;
    @Column(nullable = false, precision = 18, scale = 2) private BigDecimal amount;
    @Enumerated(EnumType.STRING) @Column(nullable = false, length = 3) private MoneyEntry.Currency currency;
    @ManyToOne(fetch = FetchType.LAZY, optional = false) private Category category;
    @Column(nullable = false) private int sortOrder;
    @Column(nullable = false) private boolean removed;

    public Favourite(long userId, int sortOrder) { this.userId = userId; this.sortOrder = sortOrder; }

    public void revise(String name, BigDecimal amount, MoneyEntry.Currency currency, Category category) {
        this.name = name.strip();
        this.amount = amount;
        this.currency = currency;
        this.category = category;
    }
    public void moveTo(int index) { sortOrder = index; }
    public void remove() { removed = true; }
}
