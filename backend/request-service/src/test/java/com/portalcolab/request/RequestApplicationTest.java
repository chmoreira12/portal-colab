package com.portalcolab.request;

import com.portalcolab.request.domain.*;
import com.portalcolab.request.dto.RequestCount;
import com.portalcolab.request.repository.EmployeeRequestRepository;
import java.time.*;
import java.util.*;
import org.junit.jupiter.api.Test;
import org.springframework.transaction.annotation.Transactional;
import static org.junit.jupiter.api.Assertions.*;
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
class RequestApplicationTest {
    @Container static final PostgreSQLContainer<?> postgres = new PostgreSQLContainer<>("postgres:17");
    @DynamicPropertySource
    static void database(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url", postgres::getJdbcUrl);
        registry.add("spring.datasource.username", postgres::getUsername);
        registry.add("spring.datasource.password", postgres::getPassword);
    }
    @Autowired MockMvc mvc;
    @Autowired EmployeeRequestRepository requests;
    @Test void healthIsUp() throws Exception {
        mvc.perform(get("/actuator/health")).andExpect(status().isOk())
            .andExpect(jsonPath("$.status").value("UP"));
    }
    @Test
    @Transactional
    void aggregatesByTypeAndStatusWithoutCountingOutsideScope() {
        UUID member=UUID.randomUUID(), manager=UUID.randomUUID(), other=UUID.randomUUID();
        UUID department=UUID.randomUUID();
        var period=List.of(new RequestPeriod(LocalDate.of(2027,1,1),LocalDate.of(2027,1,30)));
        var own=new EmployeeRequest(member,department,"COLLABORATOR",RequestType.VACATION,period,null,Instant.now());
        own.decide(RequestStatus.APPROVED,manager,"Fictitious approval",Instant.now());
        requests.saveAndFlush(own);
        requests.saveAndFlush(new EmployeeRequest(member,department,"COLLABORATOR",RequestType.VACATION,period,null,Instant.now()));
        requests.saveAndFlush(new EmployeeRequest(other,department,"COLLABORATOR",RequestType.VACATION,period,null,Instant.now()));
        requests.saveAndFlush(new EmployeeRequest(manager,department,"MANAGER",RequestType.VACATION,period,null,Instant.now()));

        var expected=Set.of(new RequestCount(RequestType.VACATION,RequestStatus.APPROVED,1),
            new RequestCount(RequestType.VACATION,RequestStatus.SUBMITTED,1));
        assertEquals(expected,new HashSet<>(requests.summarizeByEmployee(member)));
        assertEquals(expected,new HashSet<>(requests.summarizeByTeam(Set.of(member,manager),"COLLABORATOR")));
        assertEquals(List.of(new RequestCount(RequestType.VACATION,RequestStatus.SUBMITTED,1)),requests.summarizeByRole("MANAGER"));
    }
}
