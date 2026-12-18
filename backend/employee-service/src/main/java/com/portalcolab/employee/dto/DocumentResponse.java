package com.portalcolab.employee.dto;

import com.portalcolab.employee.entity.PortalDocument;
import java.time.Instant;
import java.util.UUID;

public record DocumentResponse(UUID id,String title,long sizeBytes,Instant publishedAt,Instant deactivatedAt) {
    public static DocumentResponse from(PortalDocument document) {
        return new DocumentResponse(document.getId(),document.getTitle(),document.getSizeBytes(),
            document.getPublishedAt(),document.getDeactivatedAt());
    }
}
