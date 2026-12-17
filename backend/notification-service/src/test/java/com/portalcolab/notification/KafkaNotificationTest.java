package com.portalcolab.notification;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.portalcolab.notification.event.RequestEventMessage;
import com.portalcolab.notification.integration.CurrentIdentity;
import com.portalcolab.notification.service.NotificationService;
import java.time.*;
import java.util.UUID;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.kafka.KafkaContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.utility.DockerImageName;
import static org.junit.jupiter.api.Assertions.*;
import static org.awaitility.Awaitility.await;

@SpringBootTest(properties={
    "spring.kafka.listener.auto-startup=true",
    "spring.kafka.consumer.group-id=notification-integration",
    "spring.kafka.producer.key-serializer=org.apache.kafka.common.serialization.StringSerializer",
    "spring.kafka.producer.value-serializer=org.apache.kafka.common.serialization.StringSerializer",
    "portal.events.topic=portal.notifications.integration"
})
@Testcontainers
class KafkaNotificationTest {
    @Container static final PostgreSQLContainer<?> postgres=new PostgreSQLContainer<>("postgres:17");
    @Container static final KafkaContainer broker=new KafkaContainer(DockerImageName.parse("apache/kafka:3.9.1"));
    @DynamicPropertySource
    static void properties(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url",postgres::getJdbcUrl);
        registry.add("spring.datasource.username",postgres::getUsername);
        registry.add("spring.datasource.password",postgres::getPassword);
        registry.add("spring.kafka.bootstrap-servers",broker::getBootstrapServers);
    }
    @Autowired KafkaTemplate<String,String> kafka;
    @Autowired ObjectMapper json;
    @Autowired NotificationService notifications;

    @Test void duplicateKafkaMessagesCreateOneNotificationAndLaterEventIsConsumed() throws Exception {
        var owner=new CurrentIdentity(UUID.randomUUID(),"sample@example.test","COLLABORATOR");
        var event=new RequestEventMessage(UUID.randomUUID(),UUID.randomUUID(),"REQUEST_APPROVED",owner.id(),null,Instant.now());
        var later=new RequestEventMessage(UUID.randomUUID(),event.requestId(),"REQUEST_REJECTED",owner.id(),null,Instant.now());
        String topic="portal.notifications.integration";
        String key=event.requestId().toString();
        kafka.send(topic,key,json.writeValueAsString(event)).get(30,TimeUnit.SECONDS);
        kafka.send(topic,key,json.writeValueAsString(event)).get(30,TimeUnit.SECONDS);
        kafka.send(topic,key,json.writeValueAsString(later)).get(30,TimeUnit.SECONDS);
        await().atMost(Duration.ofSeconds(45)).untilAsserted(()->{
            var received=notifications.list(owner);
            assertEquals(2,received.size());
            assertEquals(1,received.stream().filter(n->n.eventId().equals(event.eventId())).count());
            assertTrue(received.stream().anyMatch(n->n.eventId().equals(later.eventId())));
            assertEquals(2,notifications.unread(owner));
        });
    }
}
