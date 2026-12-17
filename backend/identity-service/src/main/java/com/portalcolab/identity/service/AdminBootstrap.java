package com.portalcolab.identity.service;

import com.portalcolab.identity.entity.Account;
import com.portalcolab.identity.entity.Role;
import com.portalcolab.identity.repository.AccountRepository;
import java.nio.charset.StandardCharsets;
import java.util.Locale;
import java.util.UUID;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

@Component
public class AdminBootstrap implements ApplicationRunner {
    private final AccountRepository accounts;
    private final PasswordEncoder encoder;
    private final String email;
    private final String password;

    public AdminBootstrap(AccountRepository accounts, PasswordEncoder encoder,
            @Value("${portal.admin.email:}") String email,
            @Value("${portal.admin.password:}") String password) {
        this.accounts = accounts;
        this.encoder = encoder;
        this.email = email.strip().toLowerCase(Locale.ROOT);
        this.password = password;
    }

    @Override
    public void run(ApplicationArguments args) {
        if (email.isEmpty() && password.isEmpty()) return;
        if (email.isEmpty() || email.length() > 254 || !email.contains("@") || password.length() < 12
                || password.getBytes(StandardCharsets.UTF_8).length > 72) {
            throw new IllegalStateException("Invalid administrator bootstrap configuration");
        }
        var existing = accounts.findByEmail(email);
        if (existing.isPresent()) {
            if (existing.get().getRole() != Role.ADMIN) {
                throw new IllegalStateException("Bootstrap email already belongs to a non-admin account");
            }
            return;
        }
        accounts.saveAndFlush(new Account(UUID.randomUUID(), email, encoder.encode(password), Role.ADMIN));
    }
}
