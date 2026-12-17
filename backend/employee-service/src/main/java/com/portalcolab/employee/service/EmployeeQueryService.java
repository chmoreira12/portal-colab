package com.portalcolab.employee.service;

import com.portalcolab.employee.dto.*;
import com.portalcolab.employee.entity.Employee;
import com.portalcolab.employee.integration.CurrentIdentity;
import com.portalcolab.employee.repository.EmployeeRepository;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
public class EmployeeQueryService {
    private final EmployeeRepository employees;
    public EmployeeQueryService(EmployeeRepository employees) { this.employees=employees; }

    private Employee current(CurrentIdentity identity) {
        return employees.findById(identity.id())
            .filter(e -> e.isActive() && e.isProvisioned() && e.getRole().equals(identity.role())
                && e.getEmail().equals(identity.email()) && e.getDepartment().isActive())
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.FORBIDDEN,"Professional profile unavailable"));
    }
    public record RequestContext(java.util.UUID employeeId, java.util.UUID departmentId, String role, java.util.UUID managerId) {}
    @Transactional(readOnly=true)
    public RequestContext requestContext(CurrentIdentity identity) {
        var employee=current(identity);
        var department=employee.getDepartment().getId();
        var manager=employees.findByDepartmentIdAndRoleAndActiveTrueAndProvisionedTrue(department,"MANAGER");
        return new RequestContext(employee.getId(),department,employee.getRole(),manager.map(Employee::getId).orElse(null));
    }
    @Transactional(readOnly=true)
    public EmployeeResponse me(CurrentIdentity identity) {
        return EmployeeResponse.from(current(identity));
    }
    @Transactional(readOnly=true)
    public List<TeamMemberResponse> team(CurrentIdentity identity) {
        if (!"MANAGER".equals(identity.role())) throw new ResponseStatusException(HttpStatus.FORBIDDEN);
        var manager=current(identity);
        return employees.findByDepartmentIdAndProvisionedTrueOrderByFullName(manager.getDepartment().getId())
            .stream().filter(e -> e.isActive() && "COLLABORATOR".equals(e.getRole()))
            .map(TeamMemberResponse::from).toList();
    }
}
