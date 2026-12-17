package com.portalcolab.employee.controller;

import com.portalcolab.employee.entity.Department;
import com.portalcolab.employee.service.DepartmentService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import java.util.List;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/admin/departments")
public class DepartmentController {
    private final DepartmentService service;
    public DepartmentController(DepartmentService service) { this.service = service; }
    public record NameRequest(@NotBlank @Size(max=120) String name) {}
    @GetMapping public List<com.portalcolab.employee.dto.CatalogItem> list() { return service.list(); }
    @PostMapping @ResponseStatus(HttpStatus.CREATED)
    public Department create(@Valid @RequestBody NameRequest request) { return service.create(request.name()); }
    @PutMapping("/{id}")
    public Department rename(@PathVariable UUID id, @Valid @RequestBody NameRequest request) {
        return service.rename(id, request.name());
    }
    @PutMapping("/{id}/deactivate")
    public Department deactivate(@PathVariable UUID id) { return service.deactivate(id); }
}
