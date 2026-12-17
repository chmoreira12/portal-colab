package com.portalcolab.identity;

import com.portalcolab.identity.entity.Account;
import com.portalcolab.identity.entity.Role;
import com.portalcolab.identity.repository.AccountRepository;
import com.portalcolab.identity.service.AdminBootstrap;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import java.util.Optional;
import java.util.UUID;
import static org.assertj.core.api.Assertions.*;
import static org.mockito.Mockito.*;

class AdminBootstrapTest {
    @Test
    void createsAdminWithHashedTemporaryPassword() {
        var accounts = mock(AccountRepository.class);
        var encoder = new BCryptPasswordEncoder();
        when(accounts.findByEmail("admin@example.com")).thenReturn(Optional.empty());
        new AdminBootstrap(accounts, encoder, " ADMIN@example.com ", "temporary-password").run(null);
        var captor = ArgumentCaptor.forClass(Account.class);
        verify(accounts).saveAndFlush(captor.capture());
        var account = captor.getValue();
        assertThat(account.getRole()).isEqualTo(Role.ADMIN);
        assertThat(account.isPasswordChangeRequired()).isTrue();
        assertThat(encoder.matches("temporary-password", account.getPasswordHash())).isTrue();
    }

    @Test
    void neverResetsExistingAdminPassword() {
        var accounts = mock(AccountRepository.class);
        when(accounts.findByEmail("admin@example.com")).thenReturn(Optional.of(
            new Account(UUID.randomUUID(), "admin@example.com", "existing", Role.ADMIN)));
        new AdminBootstrap(accounts, new BCryptPasswordEncoder(), "admin@example.com", "temporary-password").run(null);
        verify(accounts, never()).saveAndFlush(any());
    }
}
