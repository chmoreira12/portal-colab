package com.portalcolab.employee.controller;

import com.portalcolab.employee.entity.Position;
import com.portalcolab.employee.service.PositionService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import java.util.List;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/admin/positions")
public class PositionController {
    private final PositionService service;
    public PositionController(PositionService service) { this.service = service; }
    public record NameRequest(@NotBlank @Size(max=120) String name) {}
    @GetMapping public List<com.portalcolab.employee.dto.CatalogItem> list() { return service.list(); }
    @PostMapping @ResponseStatus(HttpStatus.CREATED)
    public Position create(@Valid @RequestBody NameRequest request) { return service.create(request.name()); }
    @PutMapping("/{id}")
    public Position rename(@PathVariable UUID id, @Valid @RequestBody NameRequest request) {
        return service.rename(id, request.name());
    }
    @PutMapping("/{id}/deactivate")
    public Position deactivate(@PathVariable UUID id) { return service.deactivate(id); }
}
