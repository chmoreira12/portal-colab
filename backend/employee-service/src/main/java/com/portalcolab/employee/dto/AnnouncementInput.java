package com.portalcolab.employee.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record AnnouncementInput(@NotBlank @Size(max=150) String title,
                                @NotBlank @Size(max=4000) String body) {}
