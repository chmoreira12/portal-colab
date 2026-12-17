package com.portalcolab.notification.controller;

import com.portalcolab.notification.dto.NotificationResponse;
import com.portalcolab.notification.integration.CurrentIdentity;
import com.portalcolab.notification.service.NotificationService;
import java.util.List;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/notifications")
public class NotificationController {
    private final NotificationService service;
    public NotificationController(NotificationService service) { this.service=service; }
    public record UnreadCount(long count) {}
    @GetMapping
    public List<NotificationResponse> list(@AuthenticationPrincipal CurrentIdentity identity) {
        return service.list(identity);
    }
    @GetMapping("/unread-count")
    public UnreadCount unread(@AuthenticationPrincipal CurrentIdentity identity) {
        return new UnreadCount(service.unread(identity));
    }
    @PutMapping("/{eventId}/read")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void read(@AuthenticationPrincipal CurrentIdentity identity,@PathVariable UUID eventId) {
        service.markRead(identity,eventId);
    }
}
