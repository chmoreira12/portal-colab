package com.portalcolab.request.event;

import java.time.Instant;
import java.util.UUID;

public record RequestEventMessage(UUID eventId, UUID requestId, String eventType,
    UUID recipientId, String recipientRole, Instant occurredAt) {
    public static RequestEventMessage from(OutboxEvent event) {
        return new RequestEventMessage(event.getId(),event.getRequestId(),event.getEventType(),
            event.getRecipientId(),event.getRecipientRole(),event.getCreatedAt());
    }
}
