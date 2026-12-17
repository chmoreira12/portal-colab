package com.portalcolab.identity.service;

import com.portalcolab.identity.dto.*;
import com.portalcolab.identity.repository.AccountRepository;
import java.nio.charset.StandardCharsets;
import java.util.Locale;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

@Service
public class AuthenticationService {
    private final AccountRepository accounts;
    private final PasswordEncoder encoder;
    private final TokenService tokens;
    private final String dummyHash;

    public AuthenticationService(AccountRepository accounts, PasswordEncoder encoder, TokenService tokens) {
        this.accounts = accounts;
        this.encoder = encoder;
        this.tokens = tokens;
        this.dummyHash = encoder.encode(java.util.UUID.randomUUID().toString());
    }

    public TokenResponse login(LoginRequest request) {
        if (request.password().getBytes(StandardCharsets.UTF_8).length > 72) throw unauthorized();
        var account = accounts.findByEmail(request.email().strip().toLowerCase(Locale.ROOT));
        boolean matches = encoder.matches(request.password(), account.map(a -> a.getPasswordHash()).orElse(dummyHash));
        if (!matches || account.isEmpty() || !account.get().isActive()) throw unauthorized();
        var user = account.get();
        return new TokenResponse(tokens.issue(user), "Bearer", user.isPasswordChangeRequired());
    }

    private ResponseStatusException unauthorized() {
        return new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Invalid credentials");
    }
}
