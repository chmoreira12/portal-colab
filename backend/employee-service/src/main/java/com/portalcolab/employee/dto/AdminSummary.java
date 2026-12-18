package com.portalcolab.employee.dto;

public record AdminSummary(long activeEmployees, long pendingEmployees, long inactiveEmployees,
                           long activeDepartments, long activePositions) {}
