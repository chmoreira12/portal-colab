package com.portalcolab.request.event;

import jakarta.persistence.*;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name="request_outbox")
public class OutboxEvent {
    @Id private UUID id;
    @Column(name="request_id", nullable=false) private UUID requestId;
    @Column(name="event_type", nullable=false, length=30) private String eventType;
    @Column(name="recipient_id") private UUID recipientId;
    @Column(name="recipient_role", length=20) private String recipientRole;
    @Column(name="created_at", nullable=false) private Instant createdAt;
    @Column(name="published_at") private Instant publishedAt;

    protected OutboxEvent() {}
    public OutboxEvent(UUID requestId, String eventType, UUID recipientId, String recipientRole) {
        this.id=UUID.randomUUID();
        this.requestId=requestId;
        this.eventType=eventType;
        this.recipientId=recipientId;
        this.recipientRole=recipientRole;
        this.createdAt=Instant.now();
    }
    public UUID getId() { return id; }
    public UUID getRequestId() { return requestId; }
    public String getEventType() { return eventType; }
    public UUID getRecipientId() { return recipientId; }
    public String getRecipientRole() { return recipientRole; }
    public Instant getCreatedAt() { return createdAt; }
    public Instant getPublishedAt() { return publishedAt; }
    public void markPublished(Instant at) { this.publishedAt=at; }
}
