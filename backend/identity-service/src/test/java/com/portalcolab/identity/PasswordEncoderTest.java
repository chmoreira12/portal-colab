package com.portalcolab.identity;

import org.junit.jupiter.api.Test;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import static org.assertj.core.api.Assertions.assertThat;

class PasswordEncoderTest {
    @Test
    void saltsAndVerifiesPasswords() {
        var encoder = new BCryptPasswordEncoder();
        String first = encoder.encode("example-password");
        String second = encoder.encode("example-password");
        assertThat(first).isNotEqualTo(second).isNotEqualTo("example-password");
        assertThat(encoder.matches("example-password", first)).isTrue();
        assertThat(encoder.matches("wrong", first)).isFalse();
    }
}
