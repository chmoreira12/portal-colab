package com.portalcolab.notification.service;

import com.portalcolab.notification.event.RequestEventMessage;
import com.portalcolab.notification.repository.NotificationStore;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class NotificationIngestion {
    private final NotificationStore store;
    public NotificationIngestion(NotificationStore store) { this.store=store; }
    @Transactional
    public boolean accept(RequestEventMessage event) {
        event.validate();
        return store.insert(event);
    }
}
