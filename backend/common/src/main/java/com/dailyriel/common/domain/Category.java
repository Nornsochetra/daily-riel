package com.dailyriel.common.domain;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import static lombok.AccessLevel.PROTECTED;

@Entity
@Table(name = "categories", uniqueConstraints = @UniqueConstraint(columnNames = {"user_id", "kind", "name"}))
@Getter
@NoArgsConstructor(access = PROTECTED)
public class Category {
    public enum Kind { INCOME, EXPENSE }

    @Id @GeneratedValue(strategy = GenerationType.IDENTITY) private Long id;
    @Column(name = "user_id", nullable = false) private Long userId;
    @Enumerated(EnumType.STRING) @Column(nullable = false, length = 10) private Kind kind;
    @Column(nullable = false, length = 100) private String name;
    @Column(nullable = false, length = 40) private String icon;
    @Column(nullable = false) private int sortOrder;
    @Column(nullable = false) private boolean hidden;
    public void setHidden(boolean hidden) { this.hidden = hidden; }

    public Category(long userId, Kind kind, String name, String icon, int sortOrder) {
        this.userId = userId;
        this.kind = kind;
        this.name = name;
        this.icon = icon;
        this.sortOrder = sortOrder;
    }
}
