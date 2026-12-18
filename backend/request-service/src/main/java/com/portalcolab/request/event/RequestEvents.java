package com.portalcolab.request.event;

import com.portalcolab.request.domain.EmployeeRequest;
import com.portalcolab.request.integration.EmployeeContext;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.*;

@Service
@Transactional(propagation=Propagation.MANDATORY)
public class RequestEvents {
    private static final org.slf4j.Logger log = org.slf4j.LoggerFactory.getLogger(RequestEvents.class);

    private final OutboxRepository outbox;
    public RequestEvents(OutboxRepository outbox) { this.outbox=outbox; }

    public void created(EmployeeRequest request, EmployeeContext context) {
        boolean manager="MANAGER".equals(context.role());
        stage(new OutboxEvent(request.getId(),"REQUEST_CREATED",
            manager ? null : context.managerId(),manager ? "ADMIN" : null));
    }

    public void reviewed(EmployeeRequest request) {
        stage(new OutboxEvent(request.getId(),"REQUEST_"+request.getStatus().name(),
            request.getEmployeeId(),null));
    }

    private void stage(OutboxEvent event) {
        outbox.save(event);
        log.atInfo().addKeyValue("eventId", event.getId())
            .addKeyValue("eventType", event.getEventType()).log("Outbox event staged");
    }
}
