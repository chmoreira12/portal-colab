package com.portalcolab.notification.service;

import com.portalcolab.notification.dto.NotificationResponse;
import com.portalcolab.notification.integration.CurrentIdentity;
import com.portalcolab.notification.repository.NotificationStore;
import java.util.List;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

@Service
public class NotificationService {
    private final NotificationStore store;
    public NotificationService(NotificationStore store) { this.store=store; }
    @Transactional(readOnly=true)
    public List<NotificationResponse> list(CurrentIdentity identity) {
        return store.list(identity.id(),identity.role());
    }
    @Transactional(readOnly=true)
    public long unread(CurrentIdentity identity) {
        return store.unread(identity.id(),identity.role());
    }
    @Transactional
    public void markRead(CurrentIdentity identity,UUID eventId) {
        if(!store.markRead(eventId,identity.id(),identity.role()))
            throw new ResponseStatusException(HttpStatus.NOT_FOUND,"Notification not found");
    }
}
