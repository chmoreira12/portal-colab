package com.portalcolab.employee.service;

import com.portalcolab.employee.dto.*;
import com.portalcolab.employee.entity.Announcement;
import com.portalcolab.employee.integration.CurrentIdentity;
import com.portalcolab.employee.repository.AnnouncementRepository;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
public class AnnouncementService {
    private final AdminAudit audit;
    private final AnnouncementRepository announcements;
    private final EmployeeQueryService employees;
    public AnnouncementService(AnnouncementRepository announcements,EmployeeQueryService employees,AdminAudit audit) {
        this.audit=audit;
        this.announcements=announcements;
        this.employees=employees;
    }
    @Transactional(readOnly=true)
    public List<AnnouncementResponse> published(CurrentIdentity identity) {
        if(!"ADMIN".equals(identity.role())) employees.me(identity);
        return announcements.findByDeactivatedAtIsNullOrderByPublishedAtDescIdDesc().stream()
            .map(AnnouncementResponse::from).toList();
    }
    @Transactional(readOnly=true)
    public List<AnnouncementResponse> all() {
        return announcements.findAllByOrderByPublishedAtDescIdDesc().stream().map(AnnouncementResponse::from).toList();
    }
    @Transactional
    public AnnouncementResponse publish(AnnouncementInput input,UUID author) {
        var result=AnnouncementResponse.from(announcements.saveAndFlush(
            new Announcement(input.title(),input.body(),author,Instant.now())));
        audit.record("ANNOUNCEMENT_PUBLISHED",result.id());
        return result;
    }
    @Transactional
    public AnnouncementResponse deactivate(UUID id,UUID author) {
        if (announcements.deactivate(id,author,Instant.now())>0) audit.record("ANNOUNCEMENT_DEACTIVATED",id);
        return AnnouncementResponse.from(announcements.findById(id)
            .orElseThrow(()->new ResponseStatusException(HttpStatus.NOT_FOUND)));
    }
}
