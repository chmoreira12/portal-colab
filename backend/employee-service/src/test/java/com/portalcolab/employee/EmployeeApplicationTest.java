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
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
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
    @Test
    @Transactional
    void announcementsAreVisibleOnlyAfterPublicationAndOnlyAdminsCanManage() throws Exception {
        var admin=new CurrentIdentity(UUID.randomUUID(),"notice-admin@example.test","ADMIN");
        var member=new CurrentIdentity(UUID.randomUUID(),"notice-member@example.test","COLLABORATOR");
        var pending=new CurrentIdentity(UUID.randomUUID(),"notice-pending@example.test","COLLABORATOR");
        org.mockito.Mockito.when(identities.current("notice-admin")).thenReturn(admin);
        org.mockito.Mockito.when(identities.current("notice-member")).thenReturn(member);
        org.mockito.Mockito.when(identities.current("notice-pending")).thenReturn(pending);
        var department=departments.saveAndFlush(new Department("Notices department"));
        var position=positions.saveAndFlush(new Position("Notices position"));
        var profile=new Employee(member.id(),member.email(),"Notice Member","20000000001","N-1","COLLABORATOR",department,position);
        profile.markProvisioned();
        employees.saveAndFlush(profile);
        employees.saveAndFlush(new Employee(pending.id(),pending.email(),"Notice Pending","20000000002","N-2","COLLABORATOR",department,position));
        String published="/api/announcements", management="/api/admin/announcements";
        String input="{\"title\":\"Fictitious announcement\",\"body\":\"Internal text\"}";
        mvc.perform(get(published)).andExpect(status().isUnauthorized());
        mvc.perform(get(published).header("Authorization","Bearer notice-pending")).andExpect(status().isForbidden());
        mvc.perform(get(management).header("Authorization","Bearer notice-member")).andExpect(status().isForbidden());
        mvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post(management)
            .header("Authorization","Bearer notice-member").contentType("application/json").content(input))
            .andExpect(status().isForbidden());
        mvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post(management)
            .header("Authorization","Bearer notice-admin").contentType("application/json").content("{\"title\":\" \", \"body\":\"text\"}"))
            .andExpect(status().isBadRequest());
        var result=mvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post(management)
            .header("Authorization","Bearer notice-admin").contentType("application/json").content(input))
            .andExpect(status().isCreated()).andExpect(jsonPath("$.active").value(true)).andReturn();
        String id=com.jayway.jsonpath.JsonPath.read(result.getResponse().getContentAsString(),"$.id");
        mvc.perform(get(published).header("Authorization","Bearer notice-member"))
            .andExpect(status().isOk()).andExpect(jsonPath("$[0].title").value("Fictitious announcement"));
        String deactivation=management+"/"+id+"/deactivate";
        mvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put(deactivation)
            .header("Authorization","Bearer notice-member")).andExpect(status().isForbidden());
        mvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put(deactivation)
            .header("Authorization","Bearer notice-admin")).andExpect(status().isOk()).andExpect(jsonPath("$.active").value(false));
        mvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put(deactivation)
            .header("Authorization","Bearer notice-admin")).andExpect(status().isOk()).andExpect(jsonPath("$.active").value(false));
        mvc.perform(get(published).header("Authorization","Bearer notice-member"))
            .andExpect(status().isOk()).andExpect(jsonPath("$").isEmpty());
        mvc.perform(get(management).header("Authorization","Bearer notice-admin"))
            .andExpect(status().isOk()).andExpect(jsonPath("$[0].active").value(false));
    }
    @Test
    @Transactional
    void pdfDocumentsRequireAuthorizationAndKeepDeactivatedFilesPrivate() throws Exception {
        var admin=new CurrentIdentity(UUID.randomUUID(),"docs-admin@example.test","ADMIN");
        var member=new CurrentIdentity(UUID.randomUUID(),"docs-member@example.test","COLLABORATOR");
        org.mockito.Mockito.when(identities.current("docs-admin")).thenReturn(admin);
        org.mockito.Mockito.when(identities.current("docs-member")).thenReturn(member);
        var department=departments.saveAndFlush(new Department("Documents department"));
        var position=positions.saveAndFlush(new Position("Documents position"));
        var profile=new Employee(member.id(),member.email(),"Document Member","30000000001","D-1","COLLABORATOR",department,position);
        profile.markProvisioned();
        employees.saveAndFlush(profile);
        String management="/api/admin/documents",published="/api/documents";
        byte[] bytes;
        try (var document = new org.apache.pdfbox.pdmodel.PDDocument();
             var output = new java.io.ByteArrayOutputStream()) {
            document.addPage(new org.apache.pdfbox.pdmodel.PDPage());
            document.save(output);
            bytes = output.toByteArray();
        }
        var pdf=new org.springframework.mock.web.MockMultipartFile("file","example.pdf","application/pdf",bytes);
        var invalid=new org.springframework.mock.web.MockMultipartFile("file","fake.pdf","application/pdf","%PDF-1.4\\ntruncated".getBytes(java.nio.charset.StandardCharsets.US_ASCII));
        mvc.perform(get(published)).andExpect(status().isUnauthorized());
        mvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart(management)
            .file(pdf).param("title","Test").header("Authorization","Bearer docs-member")).andExpect(status().isForbidden());
        mvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart(management)
            .file(invalid).param("title","Test").header("Authorization","Bearer docs-admin")).andExpect(status().isBadRequest());
        var result=mvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart(management)
            .file(pdf).param("title","Fictitious document").header("Authorization","Bearer docs-admin"))
            .andExpect(status().isCreated()).andExpect(jsonPath("$.sizeBytes").value(bytes.length))
            .andExpect(jsonPath("$.content").doesNotExist()).andReturn();
        String id=com.jayway.jsonpath.JsonPath.read(result.getResponse().getContentAsString(),"$.id");
        String download=published+"/"+id+"/download";
        mvc.perform(get(published).header("Authorization","Bearer docs-member"))
            .andExpect(status().isOk()).andExpect(jsonPath("$[0].title").value("Fictitious document"))
            .andExpect(jsonPath("$[0].content").doesNotExist());
        mvc.perform(get(download)).andExpect(status().isUnauthorized());
        mvc.perform(get(download).header("Authorization","Bearer docs-member"))
            .andExpect(status().isOk()).andExpect(content().bytes(bytes))
            .andExpect(content().contentType("application/pdf"))
            .andExpect(header().string("X-Content-Type-Options","nosniff"));
        mvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put(management+"/"+id+"/deactivate")
            .header("Authorization","Bearer docs-admin")).andExpect(status().isOk());
        mvc.perform(get(published).header("Authorization","Bearer docs-member"))
            .andExpect(status().isOk()).andExpect(jsonPath("$").isEmpty());
        mvc.perform(get(download).header("Authorization","Bearer docs-member")).andExpect(status().isNotFound());
        mvc.perform(get(download).header("Authorization","Bearer docs-admin")).andExpect(status().isOk()).andExpect(content().bytes(bytes));
    }
    @Test
    @Transactional
    void reassignmentChangesTeamAndRecordsOnlySuccessfulChanges() throws Exception {
        var admin=new CurrentIdentity(UUID.randomUUID(),"assignment-admin@example.test","ADMIN");
        var member=new CurrentIdentity(UUID.randomUUID(),"assignment-member@example.test","COLLABORATOR");
        org.mockito.Mockito.when(identities.current("edit-admin")).thenReturn(admin);
        org.mockito.Mockito.when(identities.current("edit-member")).thenReturn(member);
        var old=departments.saveAndFlush(new Department("Original team"));
        var target=departments.saveAndFlush(new Department("Destination team"));
        var position=positions.saveAndFlush(new Position("Assignment role"));
        var next=positions.saveAndFlush(new Position("Next assignment role"));
        var profile=new Employee(member.id(),member.email(),"Assignment Member","40000000001","E-1","COLLABORATOR",old,position);
        profile.markProvisioned();
        employees.saveAndFlush(profile);
        String url="/api/admin/employees/"+member.id()+"/assignment";
        String body="""
            {"departmentId":"%s","positionId":"%s","previousDepartmentId":"%s","previousPositionId":"%s"}
            """.formatted(target.getId(),next.getId(),old.getId(),position.getId());
        mvc.perform(put(url).header("Authorization","Bearer edit-member").contentType("application/json").content(body))
            .andExpect(status().isForbidden());
        mvc.perform(put(url).header("Authorization","Bearer edit-admin").contentType("application/json").content(body))
            .andExpect(status().isOk()).andExpect(jsonPath("$.departmentId").value(target.getId().toString()))
            .andExpect(jsonPath("$.positionId").value(next.getId().toString()))
            .andExpect(jsonPath("$.role").value("COLLABORATOR"));
        mvc.perform(put(url).header("Authorization","Bearer edit-admin").contentType("application/json").content(body))
            .andExpect(status().isConflict());
        org.junit.jupiter.api.Assertions.assertTrue(employees.findByDepartmentIdAndProvisionedTrueOrderByFullName(old.getId()).isEmpty());
        org.junit.jupiter.api.Assertions.assertEquals(member.id(),employees.findByDepartmentIdAndProvisionedTrueOrderByFullName(target.getId()).getFirst().getId());
        mvc.perform(get("/api/admin/audit").header("Authorization","Bearer edit-member")).andExpect(status().isForbidden());
        mvc.perform(get("/api/admin/audit").header("Authorization","Bearer edit-admin"))
            .andExpect(status().isOk()).andExpect(jsonPath("$[0].actorId").value(admin.id().toString()))
            .andExpect(jsonPath("$[0].targetId").value(member.id().toString()))
            .andExpect(jsonPath("$[0].action").value("EMPLOYEE_REASSIGNED"))
            .andExpect(jsonPath("$[0].cpf").doesNotExist());
    }
}
