package com.portalcolab.employee.dto;

import jakarta.validation.constraints.*;
import java.util.UUID;

public record CreateEmployeeRequest(@NotNull UUID id,
    @NotBlank @Email @Size(max=254) String email,
    @NotBlank @Size(max=150) String fullName,
    @NotBlank @Pattern(regexp="[0-9]{11}") String cpf,
    @NotBlank @Size(max=40) String registration,
    @NotBlank @Pattern(regexp="MANAGER|COLLABORATOR") String role,
    @NotNull UUID departmentId, @NotNull UUID positionId,
    @NotBlank @Size(min=12,max=72) String password) {}
