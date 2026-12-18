package com.portalcolab.employee.controller;

import com.portalcolab.employee.dto.*;
import com.portalcolab.employee.integration.CurrentIdentity;
import com.portalcolab.employee.service.AnnouncementService;
import jakarta.validation.Valid;
import java.util.List;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@RestController
public class AnnouncementController {
    private final AnnouncementService service;
    public AnnouncementController(AnnouncementService service) { this.service=service; }

    @GetMapping("/api/announcements")
    public List<AnnouncementResponse> published(@AuthenticationPrincipal CurrentIdentity identity) {
        return service.published(identity);
    }

    @GetMapping("/api/admin/announcements")
    public List<AnnouncementResponse> all() { return service.all(); }

    @PostMapping("/api/admin/announcements")
    @ResponseStatus(HttpStatus.CREATED)
    public AnnouncementResponse publish(@AuthenticationPrincipal CurrentIdentity identity,
        @Valid @RequestBody AnnouncementInput input) {
        return service.publish(input,identity.id());
    }

    @PutMapping("/api/admin/announcements/{id}/deactivate")
    public AnnouncementResponse deactivate(@AuthenticationPrincipal CurrentIdentity identity,@PathVariable UUID id) {
        return service.deactivate(id,identity.id());
    }
}
