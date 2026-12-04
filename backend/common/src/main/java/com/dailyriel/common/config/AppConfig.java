package com.dailyriel.common.config;

import com.dailyriel.common.properties.*;
import com.nimbusds.jose.jwk.*;
import com.nimbusds.jose.jwk.source.ImmutableJWKSet;
import java.io.IOException;
import java.time.Duration;
import org.springframework.context.annotation.*;
import org.springframework.security.converter.RsaKeyConverters;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.core.*;
import org.springframework.security.oauth2.jose.jws.SignatureAlgorithm;
import org.springframework.security.oauth2.jwt.*;

@Configuration
public class AppConfig {
    @Bean
    PasswordEncoder passwordEncoder() { return new BCryptPasswordEncoder(12); }

    @Bean
    RSAKey rsaKey(RsaKeysProperties keys) throws IOException {
        try (var pub = keys.publicKey().getInputStream(); var priv = keys.privateKey().getInputStream()) {
            var publicKey = RsaKeyConverters.x509().convert(pub);
            var privateKey = RsaKeyConverters.pkcs8().convert(priv);
            if (!publicKey.getModulus().equals(privateKey.getModulus()) || publicKey.getModulus().bitLength() < 2048) {
                throw new IllegalArgumentException("Configure a matching RSA key pair of at least 2048 bits");
            }
            return new RSAKey.Builder(publicKey).privateKey(privateKey).build();
        }
    }

    @Bean
    JwtEncoder jwtEncoder(RSAKey keys) {
        return new NimbusJwtEncoder(new ImmutableJWKSet<>(new JWKSet(keys)));
    }

    @Bean
    JwtDecoder jwtDecoder(RSAKey keys, JwtProperties properties) throws com.nimbusds.jose.JOSEException {
        var decoder = NimbusJwtDecoder.withPublicKey(keys.toRSAPublicKey())
                .signatureAlgorithm(SignatureAlgorithm.RS256).build();
        decoder.setJwtValidator(new DelegatingOAuth2TokenValidator<>(new JwtIssuerValidator(properties.issuer()),
                new JwtTimestampValidator(Duration.ZERO), new JwtClaimValidator<>("exp", value -> value != null),
                new JwtClaimValidator<String>("sub", value -> value != null && !value.isBlank())));
        return decoder;
    }
}
