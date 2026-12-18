package com.portalcolab.employee;
import com.portalcolab.employee.entity.*;
import com.portalcolab.employee.repository.*;
import com.portalcolab.employee.integration.CurrentIdentity;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@Testcontainers
class EmployeeApplicationTest {
    @Container static final PostgreSQLContainer<?> postgres = new PostgreSQLContainer<>("postgres:17");
    @DynamicPropertySource
    static void database(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url", postgres::getJdbcUrl);
        registry.add("spring.datasource.username", postgres::getUsername);
        registry.add("spring.datasource.password", postgres::getPassword);
    }
    @Autowired MockMvc mvc;
    @Autowired EmployeeRepository employees;
    @Autowired DepartmentRepository departments;
    @Autowired PositionRepository positions;
    @org.springframework.test.context.bean.override.mockito.MockitoBean
    com.portalcolab.employee.integration.IdentityClient identities;

    @Test void catalogRequiresAdministrator() throws Exception {
        var admin = new com.portalcolab.employee.integration.CurrentIdentity(java.util.UUID.randomUUID(), "admin@example.com", "ADMIN");
        var manager = new com.portalcolab.employee.integration.CurrentIdentity(java.util.UUID.randomUUID(), "manager@example.com", "MANAGER");
        org.mockito.Mockito.when(identities.current("admin")).thenReturn(admin);
        org.mockito.Mockito.when(identities.current("manager")).thenReturn(manager);
        mvc.perform(get("/api/admin/departments")).andExpect(status().isUnauthorized());
        mvc.perform(get("/api/admin/departments").header("Authorization","Bearer manager"))
            .andExpect(status().isForbidden());
        for (String catalog : new String[]{"departments","positions"}) {
            String url = "/api/admin/" + catalog;
            mvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post(url)
                .header("Authorization","Bearer admin").contentType("application/json").content("{\"name\":\"Technology\"}"))
                .andExpect(status().isCreated()).andExpect(jsonPath("$.name").value("Technology"));
            mvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post(url)
                .header("Authorization","Bearer admin").contentType("application/json").content("{\"name\":\"technology\"}"))
                .andExpect(status().isConflict());
            mvc.perform(get(url).header("Authorization","Bearer admin"))
                .andExpect(status().isOk()).andExpect(jsonPath("$[0].name").value("Technology"));
        }
    }

    @Test void identityFailureDeniesAccess() throws Exception {
        org.mockito.Mockito.when(identities.current("unavailable")).thenThrow(
            new org.springframework.web.server.ResponseStatusException(org.springframework.http.HttpStatus.SERVICE_UNAVAILABLE));
        mvc.perform(get("/api/admin/positions").header("Authorization","Bearer unavailable"))
            .andExpect(status().isServiceUnavailable());
    }

    @Test void healthIsUp() throws Exception {
        mvc.perform(get("/actuator/health")).andExpect(status().isOk())
            .andExpect(jsonPath("$.status").value("UP"));
    }
    @Test
    @Transactional
    void adminSummaryCountsStatusesAndRejectsOtherRoles() throws Exception {
        var admin=new CurrentIdentity(UUID.randomUUID(),"summary-admin@example.test","ADMIN");
        var collaborator=new CurrentIdentity(UUID.randomUUID(),"summary-member@example.test","COLLABORATOR");
        org.mockito.Mockito.when(identities.current("summary-admin")).thenReturn(admin);
        org.mockito.Mockito.when(identities.current("summary-member")).thenReturn(collaborator);
        long departmentsBefore=departments.countByActiveTrue();
        long positionsBefore=positions.countByActiveTrue();
        var department=departments.saveAndFlush(new Department("Summary department"));
        var position=positions.saveAndFlush(new Position("Summary position"));
        var active=new Employee(UUID.randomUUID(),"active@example.test","Active Test","10000000001","A-1","COLLABORATOR",department,position);
        active.markProvisioned();
        employees.saveAndFlush(active);
        employees.saveAndFlush(new Employee(UUID.randomUUID(),"pending@example.test","Pending Test","10000000002","A-2","COLLABORATOR",department,position));
        var inactive=new Employee(UUID.randomUUID(),"inactive@example.test","Inactive Test","10000000003","A-3","COLLABORATOR",department,position);
        inactive.markProvisioned();
        inactive.deactivate();
        employees.saveAndFlush(inactive);
        String path="/api/admin/employees/summary";
        mvc.perform(get(path)).andExpect(status().isUnauthorized());
        mvc.perform(get(path).header("Authorization","Bearer summary-member")).andExpect(status().isForbidden());
        mvc.perform(get(path).header("Authorization","Bearer summary-admin")).andExpect(status().isOk())
            .andExpect(jsonPath("$.activeEmployees").value(1))
            .andExpect(jsonPath("$.pendingEmployees").value(1))
            .andExpect(jsonPath("$.inactiveEmployees").value(1))
            .andExpect(jsonPath("$.activeDepartments").value((int)departmentsBefore+1))
            .andExpect(jsonPath("$.activePositions").value((int)positionsBefore+1));
    }
}
