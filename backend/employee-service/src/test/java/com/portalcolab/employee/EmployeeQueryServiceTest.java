package com.portalcolab.employee;

import com.portalcolab.employee.entity.*;
import com.portalcolab.employee.integration.CurrentIdentity;
import com.portalcolab.employee.repository.EmployeeRepository;
import com.portalcolab.employee.service.EmployeeQueryService;
import java.util.*;
import org.junit.jupiter.api.Test;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.http.HttpStatus;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class EmployeeQueryServiceTest {
    private final EmployeeRepository repository = mock(EmployeeRepository.class);
    private final EmployeeQueryService service = new EmployeeQueryService(repository);
    private final Department department = new Department("Engineering");
    private final Position position = new Position("Analyst");

    private Employee employee(String name, String role, boolean provisioned) {
        var employee = new Employee(UUID.randomUUID(), name + "@example.test", name,
            "00000000000", name, role, department, position);
        if (provisioned) employee.markProvisioned();
        return employee;
    }

    private CurrentIdentity identity(Employee employee) {
        return new CurrentIdentity(employee.getId(), employee.getEmail(), employee.getRole());
    }

    @Test
    void managerQueriesOnlyOwnDepartmentAndReturnsCollaborators() {
        var manager = employee("manager", "MANAGER", true);
        var member = employee("member", "COLLABORATOR", true);
        when(repository.findById(manager.getId())).thenReturn(Optional.of(manager));
        when(repository.findByDepartmentIdAndProvisionedTrueOrderByFullName(department.getId()))
            .thenReturn(List.of(manager, member));
        var team = service.team(identity(manager));
        assertEquals(1, team.size());
        assertEquals(member.getId(), team.getFirst().id());
        verify(repository).findByDepartmentIdAndProvisionedTrueOrderByFullName(department.getId());
    }

    @Test
    void collaboratorCannotQueryTeam() {
        var member = employee("member", "COLLABORATOR", true);
        var error = assertThrows(ResponseStatusException.class, () -> service.team(identity(member)));
        assertEquals(HttpStatus.FORBIDDEN, error.getStatusCode());
        verifyNoInteractions(repository);
    }

    @Test
    void pendingProfileCannotBeAccessed() {
        var member = employee("pending", "COLLABORATOR", false);
        when(repository.findById(member.getId())).thenReturn(Optional.of(member));
        var error = assertThrows(ResponseStatusException.class, () -> service.me(identity(member)));
        assertEquals(HttpStatus.FORBIDDEN, error.getStatusCode());
    }

    @Test
    void userReadsOwnProfessionalProfile() {
        var member = employee("member", "COLLABORATOR", true);
        when(repository.findById(member.getId())).thenReturn(Optional.of(member));
        var profile = service.me(identity(member));
        assertEquals(member.getId(), profile.id());
        assertEquals(department.getId(), profile.departmentId());
        assertEquals(position.getId(), profile.positionId());
    }
}
