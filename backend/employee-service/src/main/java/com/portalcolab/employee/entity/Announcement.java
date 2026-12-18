package com.portalcolab.employee.entity;

import jakarta.persistence.*;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name="announcements")
public class Announcement {
    @Id private UUID id;
    @Column(nullable=false,length=150) private String title;
    @Column(nullable=false,length=4000) private String body;
    @Column(name="published_by",nullable=false) private UUID publishedBy;
    @Column(name="published_at",nullable=false) private Instant publishedAt;
    @Column(name="deactivated_by") private UUID deactivatedBy;
    @Column(name="deactivated_at") private Instant deactivatedAt;

    protected Announcement() {}
    public Announcement(String title,String body,UUID author,Instant now) {
        this.id=UUID.randomUUID();
        this.title=title.strip();
        this.body=body.strip();
        this.publishedBy=author;
        this.publishedAt=now;
    }
    public UUID getId() { return id; }
    public String getTitle() { return title; }
    public String getBody() { return body; }
    public Instant getPublishedAt() { return publishedAt; }
    public boolean isActive() { return deactivatedAt==null; }
}
