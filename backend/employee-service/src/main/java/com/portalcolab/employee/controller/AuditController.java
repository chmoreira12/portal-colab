package com.portalcolab.employee.controller;

import com.portalcolab.employee.service.AdminAudit;
import java.util.List;
import org.springframework.web.bind.annotation.*;

@RestController
public class AuditController {
    private final AdminAudit audit;
    public AuditController(AdminAudit audit) { this.audit=audit; }

    @GetMapping("/api/admin/audit")
    public List<AdminAudit.Entry> recent(@RequestParam(required=false) Long before) {
        return audit.recent(before==null ? Long.MAX_VALUE : before);
    }
}
