package com.portalcolab.identity;

import com.portalcolab.identity.config.JwtConfig;
import com.portalcolab.identity.entity.Account;
import com.portalcolab.identity.entity.Role;
import com.portalcolab.identity.service.TokenService;
import org.junit.jupiter.api.Test;
import org.springframework.security.oauth2.jwt.*;
import com.nimbusds.jose.jwk.source.ImmutableSecret;
import javax.crypto.spec.SecretKeySpec;
import java.util.UUID;
import static org.assertj.core.api.Assertions.*;

class TokenServiceTest {
    @Test
    void temporaryTokenHasOnlyPasswordScope() {
        var key = new SecretKeySpec(new byte[32], "HmacSHA256");
        var service = new TokenService(new NimbusJwtEncoder(new ImmutableSecret<>(key)));
        var decoder = NimbusJwtDecoder.withSecretKey(key).build();
        decoder.setJwtValidator(JwtValidators.createDefaultWithIssuer(JwtConfig.ISSUER));
        var account = new Account(UUID.randomUUID(), "admin@example.com", "hash", Role.ADMIN);
        var token = decoder.decode(service.issue(account));
        assertThat(token.getSubject()).isEqualTo(account.getId().toString());
        assertThat(token.getClaimAsString("scope")).isEqualTo("password:change");
        assertThat(token.getClaims()).doesNotContainKey("role");
    }
}
