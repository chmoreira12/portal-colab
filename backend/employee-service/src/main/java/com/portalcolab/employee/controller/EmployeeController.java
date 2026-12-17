package com.portalcolab.employee.controller;

import com.portalcolab.employee.dto.*;
import com.portalcolab.employee.integration.CurrentIdentity;
import com.portalcolab.employee.service.EmployeeQueryService;
import java.util.List;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/employees")
public class EmployeeController {
    private final EmployeeQueryService service;
    public EmployeeController(EmployeeQueryService service) { this.service=service; }
    @GetMapping("/request-context")
    public EmployeeQueryService.RequestContext requestContext(@AuthenticationPrincipal CurrentIdentity identity) {
        return service.requestContext(identity);
    }
    @GetMapping("/me")
    public EmployeeResponse me(@AuthenticationPrincipal CurrentIdentity identity) { return service.me(identity); }
    @GetMapping("/team")
    public List<TeamMemberResponse> team(@AuthenticationPrincipal CurrentIdentity identity) { return service.team(identity); }
}
