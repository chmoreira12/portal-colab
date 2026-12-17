package com.portalcolab.notification.event;

import java.time.Instant;
import java.util.Set;
import java.util.UUID;

public record RequestEventMessage(UUID eventId, UUID requestId, String eventType,
        UUID recipientId, String recipientRole, Instant occurredAt) {
    public void validate() {
        if(eventId==null || requestId==null || occurredAt==null || eventType==null ||
                !Set.of("REQUEST_CREATED","REQUEST_APPROVED","REQUEST_REJECTED").contains(eventType))
            throw new IllegalArgumentException("Invalid request event");
        boolean personal=recipientId!=null && recipientRole==null;
        boolean admin=recipientId==null && "ADMIN".equals(recipientRole) && "REQUEST_CREATED".equals(eventType);
        if(!personal && !admin) throw new IllegalArgumentException("Invalid recipient");
    }
}
