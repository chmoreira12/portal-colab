package com.portalcolab.request.dto;
import com.portalcolab.request.domain.RequestStatus;
import jakarta.validation.constraints.*;
public record ReviewRequest(@NotNull RequestStatus decision, @NotBlank @Size(max=500) String opinion) {}
