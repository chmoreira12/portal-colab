package com.portalcolab.employee.dto;

import com.portalcolab.employee.entity.Employee;
import java.util.UUID;

public record EmployeeResponse(UUID id, String email, String fullName, String cpf,
    String registration, String role, UUID departmentId, String departmentName,
    UUID positionId, String positionName, boolean provisioned, boolean active) {
    public static EmployeeResponse from(Employee e) {
        return new EmployeeResponse(e.getId(),e.getEmail(),e.getFullName(),e.getCpf(),
            e.getRegistration(),e.getRole(),e.getDepartment().getId(),e.getDepartment().getName(),
            e.getPosition().getId(),e.getPosition().getName(),e.isProvisioned(),e.isActive());
    }
}
