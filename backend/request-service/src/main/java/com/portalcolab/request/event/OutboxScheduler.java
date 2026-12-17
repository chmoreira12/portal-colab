package com.portalcolab.request.event;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.scheduling.annotation.*;
import org.springframework.stereotype.Component;

@Component
@EnableScheduling
@ConditionalOnProperty(name="portal.outbox.enabled",havingValue="true",matchIfMissing=true)
public class OutboxScheduler {
    private static final Logger log=LoggerFactory.getLogger(OutboxScheduler.class);
    private final OutboxPublisher publisher;
    public OutboxScheduler(OutboxPublisher publisher) { this.publisher=publisher; }

    @Scheduled(fixedDelayString="${portal.outbox.interval-ms:3000}")
    public void publishPending() {
        try {
            for(int i=0;i<20;i++) {
                if(!publisher.publishNext()) return;
            }
        } catch(IllegalStateException ex) {
            log.warn("Outbox publication deferred; pending events will be retried");
        }
    }
}
