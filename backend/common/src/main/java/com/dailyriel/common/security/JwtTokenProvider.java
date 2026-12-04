package com.dailyriel.common.security;

import com.dailyriel.common.api.StatusCode;
import com.dailyriel.common.exception.BusinessException;
import com.dailyriel.common.properties.JwtProperties;
import java.time.Duration;
import java.time.Instant;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.security.oauth2.jose.jws.SignatureAlgorithm;
import org.springframework.security.oauth2.jwt.*;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class JwtTokenProvider {
    private final JwtEncoder encoder;
    private final JwtDecoder decoder;
    private final JwtProperties properties;

    public String access(String email) {
        return issue(email, UUID.randomUUID(), "ACCESS_TOKEN", properties.expiration());
    }

    public String refresh(String email, UUID id) {
        return issue(email, id, "REFRESH_TOKEN", properties.refreshExpiration());
    }

    private String issue(String email, UUID id, String type, Duration lifetime) {
        Instant now = Instant.now();
        var claims = JwtClaimsSet.builder().issuer(properties.issuer()).subject(email).id(id.toString())
                .issuedAt(now).expiresAt(now.plus(lifetime)).claim("token_type", type);
        if ("ACCESS_TOKEN".equals(type)) claims.claim("role", "USER");
        var headers = JwsHeader.with(SignatureAlgorithm.RS256).build();
        return encoder.encode(JwtEncoderParameters.from(headers, claims.build())).getTokenValue();
    }

    public Jwt readRefresh(String token) {
        try {
            Jwt jwt = decoder.decode(token);
            if ("REFRESH_TOKEN".equals(jwt.getClaimAsString("token_type")) && jwt.getId() != null) return jwt;
        } catch (JwtException ignored) {
            // The caller receives the same error for all invalid refresh tokens.
        }
        throw new BusinessException(StatusCode.UNAUTHORIZED);
    }
}
