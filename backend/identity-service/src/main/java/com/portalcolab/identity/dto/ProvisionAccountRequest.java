package com.portalcolab.identity.dto;

import com.portalcolab.identity.entity.Role;
import jakarta.validation.constraints.*;

public record ProvisionAccountRequest(@NotBlank @Email @Size(max=254) String email,
    @NotNull Role role, @NotBlank @Size(min=12,max=72) String password) {}
