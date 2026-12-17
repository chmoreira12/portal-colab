package com.portalcolab.notification.repository;

import com.portalcolab.notification.event.RequestEventMessage;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;
import java.sql.Timestamp;

@Repository
public class NotificationStore {
    private final JdbcTemplate jdbc;
    public NotificationStore(JdbcTemplate jdbc) { this.jdbc=jdbc; }
    public boolean insert(RequestEventMessage event) {
        return jdbc.update("""
            INSERT INTO notifications(event_id,request_id,event_type,recipient_id,recipient_role,occurred_at)
            VALUES (?,?,?,?,?,?) ON CONFLICT (event_id) DO NOTHING
            """,event.eventId(),event.requestId(),event.eventType(),event.recipientId(),
            event.recipientRole(),Timestamp.from(event.occurredAt()))==1;
    }
}
