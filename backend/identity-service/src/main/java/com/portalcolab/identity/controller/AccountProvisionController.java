package com.portalcolab.identity.controller;

import com.portalcolab.identity.dto.*;
import com.portalcolab.identity.service.AccountProvisionService;
import jakarta.validation.Valid;
import java.util.UUID;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/internal/accounts")
public class AccountProvisionController {
    private final AccountProvisionService service;
    public AccountProvisionController(AccountProvisionService service) { this.service=service; }
    @PutMapping("/{id}")
    public AccountResponse provision(@PathVariable UUID id,@Valid @RequestBody ProvisionAccountRequest request,
        @AuthenticationPrincipal Jwt jwt) { return service.provision(id,request,jwt); }
}
