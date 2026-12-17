package com.portalcolab.notification.integration;
import java.util.UUID;
public record CurrentIdentity(UUID id, String email, String role) {}
