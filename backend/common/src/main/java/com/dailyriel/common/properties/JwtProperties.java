package com.dailyriel.common.properties;

import jakarta.validation.constraints.*;
import java.time.Duration;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

@Validated
@ConfigurationProperties("jwt")
public record JwtProperties(@NotBlank String issuer, @NotNull Duration expiration,
                            @NotNull Duration refreshExpiration) {
    @AssertTrue(message = "JWT lifetimes must be positive")
    public boolean isLifetimeValid() {
        return expiration != null && refreshExpiration != null
                && expiration.toSeconds() > 0 && refreshExpiration.toSeconds() > 0;
    }
}
