package com.portalcolab.employee.dto;

import jakarta.validation.constraints.NotNull;
import java.util.UUID;

public record AssignmentRequest(@NotNull UUID departmentId,@NotNull UUID positionId,
    @NotNull UUID previousDepartmentId,@NotNull UUID previousPositionId) {}
