package com.dailyriel.common.domain;

import jakarta.persistence.*;
import java.time.LocalDate;

/** Only the cash effect participates in the budget. The retained backup holds the source records. */
@Entity
@Table(name = "budget_movements")
public class BudgetMovement {
    public enum Kind { OPENING, MANUAL_OPENING, GOAL_SAVED, GOAL_RETURNED, BORROWED, LENT, REPAID, RECOVERED }
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY) private Long id;
    @Column(nullable = false) private long userId;
    @Column(nullable = false) private LocalDate movementDate;
    @Enumerated(EnumType.STRING) @Column(nullable = false, length = 20) private Kind kind;
    @Column(nullable = false) private long amountCents;
}
