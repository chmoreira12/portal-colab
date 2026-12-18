package com.portalcolab.employee.dto;

import com.portalcolab.employee.entity.Announcement;
import java.time.Instant;
import java.util.UUID;

public record AnnouncementResponse(UUID id,String title,String body,Instant publishedAt,boolean active) {
    public static AnnouncementResponse from(Announcement announcement) {
        return new AnnouncementResponse(announcement.getId(),announcement.getTitle(),announcement.getBody(),
            announcement.getPublishedAt(),announcement.isActive());
    }
}
