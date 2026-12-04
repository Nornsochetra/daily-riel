package com.dailyriel.common.domain;

import jakarta.persistence.*;
import java.util.UUID;
import lombok.Getter;

@Getter
@Entity
@Table(name = "users")
public class User extends BaseEntity {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, length = 254)
    private String email;

    @Column(name = "password_hash", nullable = false, length = 60)
    private String passwordHash;

    @Column(name = "display_name", nullable = false, length = 100)
    private String displayName;

    @Column(name = "refresh_token_id")
    private UUID refreshTokenId;

    @org.hibernate.annotations.ColumnDefault("0")
    @Column(nullable = false) private long financeRevision;
    public void markFinanceChanged() { financeRevision++; }

    public void replaceRefreshToken(UUID newId) { refreshTokenId = newId; }
}
