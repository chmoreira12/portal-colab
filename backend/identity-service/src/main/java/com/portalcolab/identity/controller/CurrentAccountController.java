package com.portalcolab.identity.controller;

import com.portalcolab.identity.dto.AccountResponse;
import com.portalcolab.identity.service.CurrentAccountService;
import org.springframework.http.CacheControl;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/auth")
public class CurrentAccountController {
    private final CurrentAccountService accounts;

    public CurrentAccountController(CurrentAccountService accounts) {
        this.accounts = accounts;
    }

    @GetMapping("/me")
    public ResponseEntity<AccountResponse> me(@AuthenticationPrincipal Jwt jwt) {
        return ResponseEntity.ok().cacheControl(CacheControl.noStore()).body(accounts.get(jwt));
    }
}
