package com.portalcolab.notification.event;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.portalcolab.notification.service.NotificationIngestion;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

@Component
public class RequestEventListener {
    private static final org.slf4j.Logger log = org.slf4j.LoggerFactory.getLogger(RequestEventListener.class);

    private final ObjectMapper json;
    private final NotificationIngestion ingestion;
    public RequestEventListener(ObjectMapper json,NotificationIngestion ingestion) {
        this.json=json; this.ingestion=ingestion;
    }
    @KafkaListener(topics="${portal.events.topic}")
    public void consume(String payload) throws JsonProcessingException {
        var event = json.readValue(payload, RequestEventMessage.class);
        ingestion.accept(event);
        log.atInfo().addKeyValue("eventId", event.eventId())
            .addKeyValue("eventType", event.eventType()).log("Notification event processed");
    }
}
