package com.portalcolab.employee.service;

import com.portalcolab.employee.entity.Position;
import com.portalcolab.employee.repository.PositionRepository;
import java.util.List;
import java.util.UUID;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
public class PositionService {
    private final PositionRepository repository;
    private final com.portalcolab.employee.repository.EmployeeRepository employees;
    private final CatalogCache cache;
    public PositionService(PositionRepository repository, com.portalcolab.employee.repository.EmployeeRepository employees, CatalogCache cache) {
        this.repository = repository;
        this.employees = employees;
        this.cache = cache;
    }
    public List<com.portalcolab.employee.dto.CatalogItem> list() {
        return cache.get("positions",()->repository.findAll(Sort.by("name")).stream()
            .map(e->new com.portalcolab.employee.dto.CatalogItem(e.getId(),e.getName(),e.isActive())).toList());
    }
    @Transactional
    public Position create(String name) { return save(new Position(name)); }
    @Transactional
    public Position rename(UUID id, String name) {
        var item = repository.findById(id).orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
        item.rename(name);
        return save(item);
    }
    @Transactional
    public Position deactivate(UUID id) {
        var item = repository.findById(id).orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
        if (employees.existsByPositionIdAndActiveTrue(id))
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Catalog has active employees");
        item.deactivate();
        cache.invalidateAfterCommit("positions");
        return item;
    }
    private Position save(Position item) {
        try {
            var saved=repository.saveAndFlush(item);
            cache.invalidateAfterCommit("positions");
            return saved;
        }
        catch (DataIntegrityViolationException e) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Name already exists");
        }
    }
}
