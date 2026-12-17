package com.portalcolab.request.integration;
import java.util.UUID;
public record EmployeeContext(UUID employeeId, UUID departmentId, String role, UUID managerId) {}
