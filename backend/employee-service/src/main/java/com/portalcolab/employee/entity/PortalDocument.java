package com.portalcolab.employee.entity;

import jakarta.persistence.*;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name="portal_documents")
public class PortalDocument {
    @Id private UUID id;
    @Column(nullable=false,length=150) private String title;
    @Column(nullable=false,columnDefinition="bytea") private byte[] content;
    @Column(name="size_bytes",nullable=false) private long sizeBytes;
    @Column(name="published_by",nullable=false) private UUID publishedBy;
    @Column(name="published_at",nullable=false) private Instant publishedAt;
    @Column(name="deactivated_by") private UUID deactivatedBy;
    @Column(name="deactivated_at") private Instant deactivatedAt;

    protected PortalDocument() {}
    public PortalDocument(String title,byte[] content,UUID author,Instant now) {
        this.id=UUID.randomUUID();
        this.title=title.strip();
        this.content=content;
        this.sizeBytes=content.length;
        this.publishedBy=author;
        this.publishedAt=now;
    }
    public UUID getId() { return id; }
    public String getTitle() { return title; }
    public byte[] getContent() { return content; }
    public long getSizeBytes() { return sizeBytes; }
    public Instant getPublishedAt() { return publishedAt; }
    public Instant getDeactivatedAt() { return deactivatedAt; }
}
