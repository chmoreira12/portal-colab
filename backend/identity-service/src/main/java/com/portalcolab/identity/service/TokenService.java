package com.portalcolab.identity.service;

import com.portalcolab.identity.config.JwtConfig;
import com.portalcolab.identity.entity.Account;
import java.time.Instant;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.*;
import org.springframework.stereotype.Service;

@Service
public class TokenService {
    private final JwtEncoder encoder;
    public TokenService(JwtEncoder encoder) { this.encoder = encoder; }

    public String issue(Account account) {
        Instant now = Instant.now();
        boolean temporary = account.isPasswordChangeRequired();
        var claims = JwtClaimsSet.builder().issuer(JwtConfig.ISSUER)
            .subject(account.getId().toString()).issuedAt(now)
            .expiresAt(now.plusSeconds(temporary ? 300 : 900))
            .claim("credential_version", account.getCredentialVersion())
            .claim("scope", temporary ? "password:change" : "portal:access");
        if (!temporary) claims.claim("role", account.getRole().name());
        return encoder.encode(JwtEncoderParameters.from(
            JwsHeader.with(MacAlgorithm.HS256).build(), claims.build())).getTokenValue();
    }
}
