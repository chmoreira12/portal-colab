package com.portalcolab.identity.entity;

import jakarta.persistence.*;
import java.util.UUID;
import java.util.Locale;

@Entity
@Table(name = "accounts")
public class Account {
    @Id
    private UUID id;
    @Column(nullable = false, unique = true, length = 254)
    private String email;
    @Column(name = "password_hash", nullable = false, length = 100)
    private String passwordHash;
    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private Role role;
    @Column(nullable = false)
    private boolean active;
    @Column(name = "password_change_required", nullable = false)
    private boolean passwordChangeRequired;

    protected Account() {}

    public Account(UUID id, String email, String passwordHash, Role role) {
        this.id = id;
        this.email = email.strip().toLowerCase(Locale.ROOT);
        this.passwordHash = passwordHash;
        this.role = role;
        this.active = true;
        this.passwordChangeRequired = true;
    }

    @Column(name = "credential_version", nullable = false)
    private long credentialVersion;

    @Version
    @Column(name = "row_version", nullable = false)
    private long rowVersion;

    public long getCredentialVersion() { return credentialVersion; }

    public void changePassword(String hash) {
        passwordHash = hash;
        passwordChangeRequired = false;
        credentialVersion++;
    }

    public void deactivate() {
        if (active) {
            active = false;
            credentialVersion++;
        }
    }

    public UUID getId() { return id; }
    public String getEmail() { return email; }
    public String getPasswordHash() { return passwordHash; }
    public Role getRole() { return role; }
    public boolean isActive() { return active; }
    public boolean isPasswordChangeRequired() { return passwordChangeRequired; }
}
