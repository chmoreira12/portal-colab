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
    private final DepartmentRepository repository;
    private final com.portalcolab.employee.repository.EmployeeRepository employees;
    public DepartmentService(DepartmentRepository repository, com.portalcolab.employee.repository.EmployeeRepository employees) {
        this.repository = repository;
        this.employees = employees;
    }
    public List<Department> list() { return repository.findAll(Sort.by("name")); }
    public Department create(String name) { return save(new Department(name)); }
    @Transactional
    public Department rename(UUID id, String name) {
        var item = repository.findById(id).orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
        item.rename(name);
        return save(item);
    }
    @Transactional
    public Department deactivate(UUID id) {
        var item = repository.findById(id).orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
        if (employees.existsByDepartmentIdAndActiveTrue(id))
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Catalog has active employees");
        item.deactivate();
        return item;
    }
    private Department save(Department item) {
        try { return repository.saveAndFlush(item); }
        catch (DataIntegrityViolationException e) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Name already exists");
        }
    }
}
