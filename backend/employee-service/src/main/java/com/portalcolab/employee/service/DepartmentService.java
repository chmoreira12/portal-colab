package com.portalcolab.employee.service;

import com.portalcolab.employee.entity.Department;
import com.portalcolab.employee.repository.DepartmentRepository;
import java.util.List;
import java.util.UUID;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
public class DepartmentService {
    private final AdminAudit audit;
    private final DepartmentRepository repository;
    private final com.portalcolab.employee.repository.EmployeeRepository employees;
    private final CatalogCache cache;
    public DepartmentService(DepartmentRepository repository, com.portalcolab.employee.repository.EmployeeRepository employees, CatalogCache cache,AdminAudit audit) {
        this.audit=audit;
        this.repository = repository;
        this.employees = employees;
        this.cache = cache;
    }
    public List<com.portalcolab.employee.dto.CatalogItem> list() {
        return cache.get("departments",()->repository.findAll(Sort.by("name")).stream()
            .map(e->new com.portalcolab.employee.dto.CatalogItem(e.getId(),e.getName(),e.isActive())).toList());
    }
    @Transactional
    public Department create(String name) { 
        var result=save(new Department(name));
        audit.record("DEPARTMENT_CREATED",result.getId());
        return result;
    }
    @Transactional
    public Department rename(UUID id, String name) {
        var item = repository.findForUpdateById(id).orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
        String previous=item.getName();
        item.rename(name);
        if (!previous.equals(item.getName())) audit.record("DEPARTMENT_RENAMED",id);
        return save(item);
    }
    @Transactional
    public Department deactivate(UUID id) {
        var item = repository.findForUpdateById(id).orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
        if (employees.existsByDepartmentIdAndActiveTrue(id))
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Catalog has active employees");
        if (item.isActive()) audit.record("DEPARTMENT_DEACTIVATED",id);
        item.deactivate();
        cache.invalidateAfterCommit("departments");
        return item;
    }
    private Department save(Department item) {
        try {
            var saved=repository.saveAndFlush(item);
            cache.invalidateAfterCommit("departments");
            return saved;
        }
        catch (DataIntegrityViolationException e) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Name already exists");
        }
    }
}
