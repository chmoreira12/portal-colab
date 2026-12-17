package com.portalcolab.identity.dto;

import com.portalcolab.identity.entity.Role;
import java.util.UUID;

public record AccountResponse(UUID id, String email, Role role) {}
