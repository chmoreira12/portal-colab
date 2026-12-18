package com.portalcolab.request;

import com.portalcolab.request.domain.*;
import com.portalcolab.request.dto.RequestCount;
import com.portalcolab.request.repository.EmployeeRequestRepository;
import com.portalcolab.request.event.RequestEvents;
import com.portalcolab.request.integration.EmployeeContext;
import com.portalcolab.request.integration.CurrentIdentity;
import com.portalcolab.request.dto.ReviewRequest;
import com.portalcolab.request.service.RequestService;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.support.TransactionTemplate;
import org.springframework.dao.OptimisticLockingFailureException;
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
    @Autowired TransactionTemplate transactions;
    @Autowired RequestEvents events;
    @Autowired com.portalcolab.request.event.OutboxPublisher publisher;
    @org.springframework.test.context.bean.override.mockito.MockitoBean
    org.springframework.kafka.core.KafkaTemplate<String,String> kafka;
    @Autowired RequestService service;
    @Autowired JdbcTemplate jdbc;

    private EmployeeRequest managerRequest() {
        var start=LocalDate.of(2028,1,1);
        return new EmployeeRequest(UUID.randomUUID(),UUID.randomUUID(),"MANAGER",RequestType.VACATION,
            List.of(new RequestPeriod(start,start.plusDays(29))),null,Instant.now());
    }

    private int eventCount(UUID id) {
        return jdbc.queryForObject("select count(*) from request_outbox where request_id=?",Integer.class,id);
    }

    @Test void rollbackRemovesRequestAndCreationEvent() {
        var request=managerRequest();
        transactions.executeWithoutResult(tx->{
            var saved=requests.saveAndFlush(request);
            events.created(saved,new EmployeeContext(saved.getEmployeeId(),saved.getDepartmentId(),"MANAGER",null));
            requests.flush();
            assertEquals(1,eventCount(saved.getId()));
            tx.setRollbackOnly();
        });
        assertFalse(requests.existsById(request.getId()));
        assertEquals(0,eventCount(request.getId()));
    }

    @Test void staleReviewCannotOverwriteCommittedDecisionOrPublishTwice() {
        var id=requests.saveAndFlush(managerRequest()).getId();
        try {
            var stale=requests.findById(id).orElseThrow();
            var reviewer=new CurrentIdentity(UUID.randomUUID(),"reviewer@example.test","ADMIN");
            service.review(reviewer,"test-token",id,new ReviewRequest(RequestStatus.APPROVED,"First decision"));
            stale.decide(RequestStatus.REJECTED,UUID.randomUUID(),"Stale decision",Instant.now());
            assertThrows(OptimisticLockingFailureException.class,()->transactions.executeWithoutResult(tx->{
                var second=requests.saveAndFlush(stale);
                events.reviewed(second);
            }));
            var result=requests.findById(id).orElseThrow();
            assertEquals(RequestStatus.APPROVED,result.getStatus());
            assertEquals(reviewer.id(),result.getReviewerId());
            assertEquals(1,eventCount(id));
            assertEquals("REQUEST_APPROVED",jdbc.queryForObject(
                "select event_type from request_outbox where request_id=?",String.class,id));
        } finally {
            jdbc.update("delete from request_outbox where request_id=?",id);
            requests.deleteById(id);
        }
    }
    @Test void failedPublicationRemainsPendingAndRetryKeepsEventIdentity() throws Exception {
        var request=managerRequest();
        transactions.executeWithoutResult(tx->{
            var saved=requests.saveAndFlush(request);
            events.created(saved,new EmployeeContext(saved.getEmployeeId(),saved.getDepartmentId(),"MANAGER",null));
        });
        var id=request.getId();
        try {
            var eventId=jdbc.queryForObject("select id from request_outbox where request_id=?",UUID.class,id);
            org.mockito.Mockito.when(kafka.send(org.mockito.ArgumentMatchers.eq("portal.requests.v1"),
                    org.mockito.ArgumentMatchers.eq(id.toString()),org.mockito.ArgumentMatchers.anyString()))
                .thenReturn(java.util.concurrent.CompletableFuture.failedFuture(new IllegalStateException("Broker unavailable")))
                .thenReturn(java.util.concurrent.CompletableFuture.completedFuture(null));
            assertThrows(IllegalStateException.class,()->publisher.publishNext());
            String published="select count(*) from request_outbox where request_id=? and published_at is not null";
            assertEquals(0,jdbc.queryForObject(published,Integer.class,id));
            assertTrue(publisher.publishNext());
            assertEquals(1,jdbc.queryForObject(published,Integer.class,id));
            assertFalse(publisher.publishNext());
            var payload=org.mockito.ArgumentCaptor.forClass(String.class);
            org.mockito.Mockito.verify(kafka,org.mockito.Mockito.times(2))
                .send(org.mockito.ArgumentMatchers.eq("portal.requests.v1"),
                    org.mockito.ArgumentMatchers.eq(id.toString()),payload.capture());
            assertEquals(payload.getAllValues().getFirst(),payload.getAllValues().getLast());
            var parsed=new com.fasterxml.jackson.databind.ObjectMapper().readTree(payload.getValue());
            assertEquals(eventId.toString(),parsed.get("eventId").asText());
            assertEquals("REQUEST_CREATED",parsed.get("eventType").asText());
            assertEquals("ADMIN",parsed.get("recipientRole").asText());
        } finally {
            jdbc.update("delete from request_outbox where request_id=?",id);
            requests.deleteById(id);
        }
    }

    @Autowired com.portalcolab.request.service.RequestSubmission submissions;
    @org.springframework.test.context.bean.override.mockito.MockitoBean
    com.portalcolab.request.integration.EmployeeClient employees;

    @Test
    @Transactional
    void submissionKeysBelongToOneEmployeeAndDoNotRepeatCreationEvents() {
        UUID key = UUID.randomUUID();
        var input = new com.portalcolab.request.dto.CreateRequest(RequestType.PATERNITY_LEAVE,
            null, LocalDate.of(2028,1,1), LocalDate.of(2028,1,2), "Test leave");
        Set<UUID> ids = new HashSet<>();
        for (int i = 0; i < 2; i++) {
            var user = new CurrentIdentity(UUID.randomUUID(), "user" + i + "@example.test", "MANAGER");
            org.mockito.Mockito.when(employees.current(user, "test-token"))
                .thenReturn(new EmployeeContext(user.id(), UUID.randomUUID(), "MANAGER", null));
            var first = submissions.submit(user, "test-token", input, key);
            var replay = submissions.submit(user, "test-token", input, key);
            assertEquals(first.id(), replay.id());
            assertEquals(user.id(), replay.employeeId());
            requests.flush();
            assertEquals(1, eventCount(first.id()));
            assertTrue(ids.add(first.id()));
        }
    }
}
