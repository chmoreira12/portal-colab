package com.portalcolab.employee;
import org.junit.jupiter.api.Test;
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
}
