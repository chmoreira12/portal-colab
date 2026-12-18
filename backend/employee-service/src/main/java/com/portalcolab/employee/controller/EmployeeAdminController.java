package com.portalcolab.employee.controller;

import com.portalcolab.employee.dto.*;
import com.portalcolab.employee.service.*;
import jakarta.validation.Valid;
import java.util.List;
import java.util.UUID;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/admin/employees")
public class EmployeeAdminController {
    private final EmployeeRegistrationService registration;
    private final EmployeeProfileStore profiles;
    public record Link(UUID id,String email,String role) {}
    public EmployeeAdminController(EmployeeRegistrationService registration,EmployeeProfileStore profiles) {
        this.registration=registration; this.profiles=profiles;
    }
    @PostMapping
    public EmployeeResponse register(@Valid @RequestBody CreateEmployeeRequest request,
            @RequestHeader("Authorization") String authorization) {
        return registration.register(request,authorization.substring(7));
    }
    @PutMapping("/{id}/assignment")
    public EmployeeResponse reassign(@PathVariable UUID id,@Valid @RequestBody AssignmentRequest input) {
        return profiles.reassign(id,input);
    }
    @PutMapping("/{id}/deactivate")
    public EmployeeResponse deactivate(@PathVariable UUID id,@RequestHeader("Authorization") String authorization) {
        return registration.deactivate(id,authorization.substring(7));
    }
    @GetMapping public List<EmployeeResponse> list() { return profiles.list(); }
    @GetMapping("/summary") public AdminSummary summary() { return profiles.summary(); }
    @GetMapping("/{id}/link")
    public Link link(@PathVariable UUID id) {
        var profile=profiles.get(id);
        if(!profile.active()) throw new org.springframework.web.server.ResponseStatusException(org.springframework.http.HttpStatus.CONFLICT,"Inactive employee");
        return new Link(profile.id(),profile.email(),profile.role());
    }
}
