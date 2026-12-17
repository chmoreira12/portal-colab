package com.portalcolab.identity.service;

import com.portalcolab.identity.dto.AccountResponse;
import com.portalcolab.identity.repository.AccountRepository;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

@Service
public class CurrentAccountService {
    private final AccountRepository accounts;

    public CurrentAccountService(AccountRepository accounts) {
        this.accounts = accounts;
    }

    public AccountResponse get(Jwt jwt) {
        UUID id;
        try {
            id = UUID.fromString(jwt.getSubject());
        } catch (IllegalArgumentException | NullPointerException ex) {
            throw unauthorized();
        }
        var account = accounts.findById(id).orElseThrow(this::unauthorized);
        Object version = jwt.getClaims().get("credential_version");
        if (!account.isActive() || account.isPasswordChangeRequired()
                || !(version instanceof Number n) || n.longValue() != account.getCredentialVersion()
                || !account.getRole().name().equals(jwt.getClaimAsString("role"))) {
            throw unauthorized();
        }
        return new AccountResponse(account.getId(), account.getEmail(), account.getRole());
    }

    private ResponseStatusException unauthorized() {
        return new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Invalid access token");
    }
}
