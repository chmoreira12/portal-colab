package com.portalcolab.identity.service;

import com.portalcolab.identity.dto.*;
import com.portalcolab.identity.repository.AccountRepository;
import java.nio.charset.StandardCharsets;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
public class PasswordService {
    private final AccountRepository accounts;
    private final PasswordEncoder encoder;
    private final TokenService tokens;

    public PasswordService(AccountRepository accounts, PasswordEncoder encoder, TokenService tokens) {
        this.accounts = accounts;
        this.encoder = encoder;
        this.tokens = tokens;
    }

    @Transactional
    public TokenResponse change(Jwt jwt, ChangePasswordRequest request) {
        var account = accounts.findById(UUID.fromString(jwt.getSubject()))
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED));
        Object version = jwt.getClaims().get("credential_version");
        if (!account.isActive() || !(version instanceof Number n)
                || n.longValue() != account.getCredentialVersion()
                || request.currentPassword().getBytes(StandardCharsets.UTF_8).length > 72
                || !encoder.matches(request.currentPassword(), account.getPasswordHash())) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Invalid credentials");
        }
        if (request.newPassword().getBytes(StandardCharsets.UTF_8).length > 72
                || encoder.matches(request.newPassword(), account.getPasswordHash())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Choose a different password of at most 72 UTF-8 bytes");
        }
        account.changePassword(encoder.encode(request.newPassword()));
        accounts.saveAndFlush(account);
        return new TokenResponse(tokens.issue(account), "Bearer", false);
    }
}
