package com.portalcolab.notification;

import com.portalcolab.notification.event.RequestEventMessage;
import com.portalcolab.notification.integration.CurrentIdentity;
import com.portalcolab.notification.service.NotificationIngestion;
import com.portalcolab.notification.service.NotificationService;
import java.time.Instant;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.http.HttpStatus;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest(properties="spring.kafka.listener.auto-startup=false")
@Testcontainers
class NotificationPersistenceTest {
    @Container static final PostgreSQLContainer<?> postgres=new PostgreSQLContainer<>("postgres:17");
    @DynamicPropertySource
    static void database(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url",postgres::getJdbcUrl);
        registry.add("spring.datasource.username",postgres::getUsername);
        registry.add("spring.datasource.password",postgres::getPassword);
    }
    @Autowired NotificationIngestion ingestion;
    @Autowired NotificationService notifications;

    private CurrentIdentity user(String role) {
        return new CurrentIdentity(UUID.randomUUID(),"sample@example.test",role);
    }

    @Test void duplicateEventsAreStoredOnceAndReadTrackingIsIdempotent() {
        var owner=user("COLLABORATOR");
        var other=user("COLLABORATOR");
        var event=new RequestEventMessage(UUID.randomUUID(),UUID.randomUUID(),
            "REQUEST_APPROVED",owner.id(),null,Instant.now());
        assertTrue(ingestion.accept(event));
        assertFalse(ingestion.accept(event));
        assertEquals(1,notifications.list(owner).size());
        assertEquals(1,notifications.unread(owner));
        assertTrue(notifications.list(other).isEmpty());
        assertEquals(HttpStatus.NOT_FOUND,assertThrows(ResponseStatusException.class,
            ()->notifications.markRead(other,event.eventId())).getStatusCode());
        notifications.markRead(owner,event.eventId());
        var firstRead=notifications.list(owner).getFirst().readAt();
        assertNotNull(firstRead);
        notifications.markRead(owner,event.eventId());
        assertEquals(firstRead,notifications.list(owner).getFirst().readAt());
        assertEquals(0,notifications.unread(owner));
    }

    @Test void administratorNotificationsHaveIndependentReadState() {
        var first=user("ADMIN");
        var second=user("ADMIN");
        var collaborator=user("COLLABORATOR");
        var event=new RequestEventMessage(UUID.randomUUID(),UUID.randomUUID(),
            "REQUEST_CREATED",null,"ADMIN",Instant.now());
        assertTrue(ingestion.accept(event));
        assertTrue(notifications.list(collaborator).isEmpty());
        assertEquals(1,notifications.unread(first));
        assertEquals(1,notifications.unread(second));
        notifications.markRead(first,event.eventId());
        assertEquals(0,notifications.unread(first));
        assertEquals(1,notifications.unread(second));
    }
}
