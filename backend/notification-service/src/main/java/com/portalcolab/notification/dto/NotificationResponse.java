package com.portalcolab.notification.dto;

import java.time.Instant;
import java.util.UUID;

public record NotificationResponse(UUID eventId, UUID requestId, String eventType,
    Instant occurredAt, Instant readAt) {}
