package com.portalcolab.identity.controller;

import com.portalcolab.identity.service.AccountDeactivationService;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/internal/accounts")
public class AccountDeactivationController {
    private final AccountDeactivationService service;
    public AccountDeactivationController(AccountDeactivationService service) { this.service = service; }
    @PutMapping("/{id}/deactivate")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deactivate(@PathVariable UUID id, @AuthenticationPrincipal Jwt jwt) {
        service.deactivate(id, jwt);
    }
}
