package com.portalcolab.identity.service;

import com.portalcolab.identity.dto.*;
import com.portalcolab.identity.entity.*;
import com.portalcolab.identity.repository.AccountRepository;
import java.nio.charset.StandardCharsets;
import java.util.*;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

@Service
public class AccountProvisionService {
    private final AccountRepository accounts;
    private final CurrentAccountService current;
    private final EmployeeLinkClient links;
    private final PasswordEncoder encoder;
    public AccountProvisionService(AccountRepository accounts, CurrentAccountService current,
            EmployeeLinkClient links, PasswordEncoder encoder) {
        this.accounts=accounts; this.current=current; this.links=links; this.encoder=encoder;
    }
    public AccountResponse provision(UUID id, ProvisionAccountRequest request, Jwt jwt) {
        if (current.get(jwt).role()!=Role.ADMIN || request.role()==Role.ADMIN)
            throw new ResponseStatusException(HttpStatus.FORBIDDEN);
        String email=request.email().strip().toLowerCase(Locale.ROOT);
        if (request.password().getBytes(StandardCharsets.UTF_8).length>72)
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"Password too long");
        var link=links.get(id,jwt.getTokenValue());
        if (link==null || !id.equals(link.id()) || !email.equals(link.email()) || !request.role().name().equals(link.role()))
            throw new ResponseStatusException(HttpStatus.CONFLICT,"Employee linkage mismatch");
        var existing=accounts.findById(id);
        if(existing.isPresent()) {
            var account=existing.get();
            if (!account.getEmail().equals(email) || account.getRole()!=request.role())
                throw new ResponseStatusException(HttpStatus.CONFLICT,"Account mismatch");
            return new AccountResponse(id,email,account.getRole());
        }
        try {
            accounts.saveAndFlush(new Account(id,email,encoder.encode(request.password()),request.role()));
        } catch(DataIntegrityViolationException ex) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,"Account already exists");
        }
        return new AccountResponse(id,email,request.role());
    }
}
