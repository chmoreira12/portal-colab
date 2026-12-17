package com.portalcolab.employee.dto;

import com.portalcolab.employee.entity.Employee;
import java.util.UUID;

public record TeamMemberResponse(UUID id, String fullName, String email, String positionName) {
    public static TeamMemberResponse from(Employee e) {
        return new TeamMemberResponse(e.getId(),e.getFullName(),e.getEmail(),e.getPosition().getName());
    }
}
