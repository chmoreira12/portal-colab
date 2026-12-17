package com.portalcolab.identity.service;

import com.portalcolab.identity.entity.Role;
import com.portalcolab.identity.repository.AccountRepository;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
public class AccountDeactivationService {
    private final AccountRepository accounts;
    private final CurrentAccountService current;
    public AccountDeactivationService(AccountRepository accounts, CurrentAccountService current) {
        this.accounts = accounts;
        this.current = current;
    }
    @Transactional
    public void deactivate(UUID id, Jwt jwt) {
        if (current.get(jwt).role() != Role.ADMIN)
            throw new ResponseStatusException(HttpStatus.FORBIDDEN);
        var account = accounts.findById(id).orElseThrow(
            () -> new ResponseStatusException(HttpStatus.NOT_FOUND));
        if (account.getRole() == Role.ADMIN)
            throw new ResponseStatusException(HttpStatus.FORBIDDEN);
        account.deactivate();
    }
}
