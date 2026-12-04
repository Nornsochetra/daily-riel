package com.dailyriel.common.properties;

import jakarta.validation.constraints.NotNull;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.core.io.Resource;
import org.springframework.validation.annotation.Validated;

@Validated
@ConfigurationProperties("rsa")
public record RsaKeysProperties(@NotNull Resource publicKey, @NotNull Resource privateKey) {}
