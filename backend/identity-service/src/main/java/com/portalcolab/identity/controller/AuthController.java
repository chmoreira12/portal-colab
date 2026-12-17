package com.portalcolab.identity.controller;

import com.portalcolab.identity.dto.*;
import com.portalcolab.identity.service.AuthenticationService;
import jakarta.validation.Valid;
import org.springframework.http.CacheControl;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/auth")
public class AuthController {
    private final AuthenticationService authentication;
    private final com.portalcolab.identity.service.PasswordService passwords;
    public AuthController(AuthenticationService authentication, com.portalcolab.identity.service.PasswordService passwords) {
        this.authentication = authentication;
        this.passwords = passwords;
    }

    @PostMapping("/change-password")
    public ResponseEntity<TokenResponse> changePassword(
            @org.springframework.security.core.annotation.AuthenticationPrincipal org.springframework.security.oauth2.jwt.Jwt jwt,
            @Valid @RequestBody ChangePasswordRequest request) {
        return ResponseEntity.ok().cacheControl(CacheControl.noStore()).body(passwords.change(jwt, request));
    }

    @PostMapping("/login")
    public ResponseEntity<TokenResponse> login(@Valid @RequestBody LoginRequest request) {
        return ResponseEntity.ok().cacheControl(CacheControl.noStore()).body(authentication.login(request));
    }
}
