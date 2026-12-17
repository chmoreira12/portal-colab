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
    public java.util.List<com.portalcolab.notification.dto.NotificationResponse> list(java.util.UUID reader, String role) {
        return jdbc.query("""
            SELECT n.event_id,n.request_id,n.event_type,n.occurred_at,r.read_at
            FROM notifications n LEFT JOIN notification_reads r
                ON r.event_id=n.event_id AND r.reader_id=?
            WHERE n.recipient_id=? OR n.recipient_role=?
            ORDER BY n.occurred_at DESC,n.event_id
            """,(rs,i)->new com.portalcolab.notification.dto.NotificationResponse(
                rs.getObject("event_id",java.util.UUID.class),rs.getObject("request_id",java.util.UUID.class),
                rs.getString("event_type"),rs.getTimestamp("occurred_at").toInstant(),
                rs.getTimestamp("read_at")==null?null:rs.getTimestamp("read_at").toInstant()),reader,reader,role);
    }

    public long unread(java.util.UUID reader,String role) {
        return jdbc.queryForObject("""
            SELECT count(*) FROM notifications n
            WHERE (n.recipient_id=? OR n.recipient_role=?)
            AND NOT EXISTS (SELECT 1 FROM notification_reads r WHERE r.event_id=n.event_id AND r.reader_id=?)
            """,Long.class,reader,role,reader);
    }

    public boolean markRead(java.util.UUID eventId,java.util.UUID reader,String role) {
        jdbc.update("""
            INSERT INTO notification_reads(event_id,reader_id,read_at)
            SELECT event_id,?,now() FROM notifications
            WHERE event_id=? AND (recipient_id=? OR recipient_role=?)
            ON CONFLICT(event_id,reader_id) DO NOTHING
            """,reader,eventId,reader,role);
        return Boolean.TRUE.equals(jdbc.queryForObject("""
            SELECT EXISTS(SELECT 1 FROM notifications WHERE event_id=? AND (recipient_id=? OR recipient_role=?))
            """,Boolean.class,eventId,reader,role));
    }
}
