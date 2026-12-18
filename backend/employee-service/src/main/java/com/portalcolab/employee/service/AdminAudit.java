package com.portalcolab.employee.service;

import com.portalcolab.employee.integration.CurrentIdentity;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AdminAudit {
    private final JdbcTemplate jdbc;
    public AdminAudit(JdbcTemplate jdbc) { this.jdbc=jdbc; }

    @Transactional(propagation=Propagation.MANDATORY)
    public void record(String action, UUID target) {
        var auth=SecurityContextHolder.getContext().getAuthentication();
        UUID actor=auth!=null && auth.getPrincipal() instanceof CurrentIdentity user ? user.id() : null;
        jdbc.update("insert into admin_audit(actor_id,action,target_id) values (?,?,?)",actor,action,target);
    }

    public record Entry(long id,Instant occurredAt,UUID actorId,String action,UUID targetId) {}

    public List<Entry> recent(long before) {
        return jdbc.query("""
            select id,occurred_at,actor_id,action,target_id from admin_audit
            where id < ? order by id desc limit 50
            """, (rs,row)->new Entry(rs.getLong("id"),rs.getTimestamp("occurred_at").toInstant(),
                rs.getObject("actor_id",UUID.class),rs.getString("action"),rs.getObject("target_id",UUID.class)),before);
    }
}
