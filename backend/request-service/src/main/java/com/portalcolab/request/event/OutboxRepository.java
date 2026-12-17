package com.portalcolab.request.event;

import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface OutboxRepository extends JpaRepository<OutboxEvent, UUID> {
    @org.springframework.data.jpa.repository.Query(value="SELECT * FROM request_outbox WHERE published_at IS NULL ORDER BY created_at, id LIMIT 1 FOR UPDATE SKIP LOCKED",nativeQuery=true)
    java.util.Optional<OutboxEvent> lockNextPending();
}
