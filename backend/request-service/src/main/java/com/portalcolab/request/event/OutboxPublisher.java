package com.portalcolab.request.event;

import com.fasterxml.jackson.databind.ObjectMapper;
import java.time.Instant;
import java.util.concurrent.TimeUnit;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class OutboxPublisher {
    private static final org.slf4j.Logger log = org.slf4j.LoggerFactory.getLogger(OutboxPublisher.class);

    private final OutboxRepository outbox;
    private final KafkaTemplate<String,String> kafka;
    private final ObjectMapper json;
    private final String topic;

    public OutboxPublisher(OutboxRepository outbox,KafkaTemplate<String,String> kafka,
            ObjectMapper json,@Value("${portal.outbox.topic}") String topic) {
        this.outbox=outbox;
        this.kafka=kafka;
        this.json=json;
        this.topic=topic;
    }
    @Transactional
    public boolean publishNext() {
        var pending=outbox.lockNextPending();
        if(pending.isEmpty()) return false;
        var event=pending.get();
        try {
            var payload=json.writeValueAsString(RequestEventMessage.from(event));
            kafka.send(topic,event.getRequestId().toString(),payload).get(15,TimeUnit.SECONDS);
            log.atInfo().addKeyValue("eventId", event.getId())
                .addKeyValue("eventType", event.getEventType()).log("Kafka send acknowledged");
            event.markPublished(Instant.now());
            return true;
        } catch(InterruptedException ex) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("Outbox publication interrupted",ex);
        } catch(Exception ex) {
            throw new IllegalStateException("Outbox publication failed",ex);
        }
    }
}
