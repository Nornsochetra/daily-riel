package com.dailyriel.api.auth.service;

import com.dailyriel.api.auth.mapper.UserMapper;
import com.dailyriel.api.auth.payload.*;
import com.dailyriel.common.api.StatusCode;
import com.dailyriel.common.domain.User;
import com.dailyriel.common.exception.BusinessException;
import com.dailyriel.common.repository.UserRepository;
import com.dailyriel.common.security.JwtTokenProvider;
import java.util.Locale;
import java.util.UUID;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AuthService {
    private final UserRepository users;
    private final PasswordEncoder passwords;
    private final JwtTokenProvider tokens;
    private final UserMapper mapper;
    private final String dummyHash;

    public AuthService(UserRepository users, PasswordEncoder passwords, JwtTokenProvider tokens, UserMapper mapper) {
        this.users = users;
        this.passwords = passwords;
        this.tokens = tokens;
        this.mapper = mapper;
        this.dummyHash = passwords.encode(UUID.randomUUID().toString());
    }

    @Transactional
    public TokenResponse login(LoginRequest request) {
        var user = users.lockByEmail(request.email().strip().toLowerCase(Locale.ROOT));
        var hash = user.map(User::getPasswordHash).orElse(dummyHash);
        if (!passwords.matches(request.password(), hash) || user.isEmpty()) {
            throw new BusinessException(StatusCode.INVALID_CREDENTIALS);
        }
        return issue(user.get());
    }

    @Transactional
    public TokenResponse refresh(String token) {
        var jwt = tokens.readRefresh(token);
        var user = users.lockByEmail(jwt.getSubject()).orElseThrow(() -> new BusinessException(StatusCode.UNAUTHORIZED));
        if (user.getRefreshTokenId() == null || !user.getRefreshTokenId().toString().equals(jwt.getId())) {
            throw new BusinessException(StatusCode.UNAUTHORIZED);
        }
        return issue(user);
    }

    private TokenResponse issue(User user) {
        var id = UUID.randomUUID();
        user.replaceRefreshToken(id);
        return new TokenResponse(tokens.access(user.getEmail()), tokens.refresh(user.getEmail(), id), "Bearer");
    }

    @Transactional(readOnly = true)
    public UserResponse me(String email) {
        return users.findByEmail(email).map(mapper::toResponse)
                .orElseThrow(() -> new BusinessException(StatusCode.UNAUTHORIZED));
    }

    @Transactional
    public void logout(String email) {
        users.lockByEmail(email).ifPresent(user -> user.replaceRefreshToken(null));
    }
}
