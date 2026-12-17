package com.portalcolab.request.integration;
import java.util.UUID;
public record CurrentIdentity(UUID id, String email, String role) {}
