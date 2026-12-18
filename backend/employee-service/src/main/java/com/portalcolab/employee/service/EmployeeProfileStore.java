package com.portalcolab.employee.service;

import com.portalcolab.employee.dto.*;
import com.portalcolab.employee.entity.Employee;
import com.portalcolab.employee.repository.*;
import java.util.*;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
public class EmployeeProfileStore {
    private final AdminAudit audit;
    private final EmployeeRepository employees;
    private final DepartmentRepository departments;
    private final PositionRepository positions;
    public EmployeeProfileStore(EmployeeRepository employees,DepartmentRepository departments,PositionRepository positions,AdminAudit audit) {
        this.audit=audit;
        this.employees=employees; this.departments=departments; this.positions=positions;
    }
    @Transactional
    public EmployeeResponse reserve(CreateEmployeeRequest r) {
        String email=r.email().strip().toLowerCase(Locale.ROOT);
        var existing=employees.findById(r.id());
        if(existing.isPresent()) {
            var e=EmployeeResponse.from(existing.get());
            if(!e.email().equals(email)||!e.fullName().equals(r.fullName().strip())
                ||!e.cpf().equals(r.cpf())||!e.registration().equals(r.registration().strip())
                ||!e.role().equals(r.role())||!e.departmentId().equals(r.departmentId())
                ||!e.positionId().equals(r.positionId()))
                throw new ResponseStatusException(HttpStatus.CONFLICT,"Registration ID already used");
            if (!e.active()) throw new ResponseStatusException(HttpStatus.CONFLICT,"Employee is inactive");
            return e;
        }
        var department=departments.findForUpdateById(r.departmentId()).filter(d->d.isActive())
            .orElseThrow(()->new ResponseStatusException(HttpStatus.BAD_REQUEST,"Invalid department"));
        var position=positions.findForUpdateById(r.positionId()).filter(p->p.isActive())
            .orElseThrow(()->new ResponseStatusException(HttpStatus.BAD_REQUEST,"Invalid position"));
        audit.record("EMPLOYEE_RESERVED",r.id());
        return EmployeeResponse.from(employees.saveAndFlush(new Employee(r.id(),email,r.fullName().strip(),
            r.cpf(),r.registration().strip(),r.role(),department,position)));
    }
    @Transactional
    public EmployeeResponse reassign(UUID id,AssignmentRequest input) {
        var employee=employees.findForUpdateById(id)
            .orElseThrow(()->new ResponseStatusException(HttpStatus.NOT_FOUND));
        if(!employee.isActive() || !employee.isProvisioned())
            throw new ResponseStatusException(HttpStatus.CONFLICT,"Active provisioned profile required");
        var current=EmployeeResponse.from(employee);
        if(!current.departmentId().equals(input.previousDepartmentId())
            || !current.positionId().equals(input.previousPositionId()))
            throw new ResponseStatusException(HttpStatus.CONFLICT,"Assignment changed");
        if(current.departmentId().equals(input.departmentId()) && current.positionId().equals(input.positionId()))
            return current;
        var department=departments.findForUpdateById(input.departmentId()).filter(d->d.isActive())
            .orElseThrow(()->new ResponseStatusException(HttpStatus.BAD_REQUEST,"Invalid department"));
        var position=positions.findForUpdateById(input.positionId()).filter(p->p.isActive())
            .orElseThrow(()->new ResponseStatusException(HttpStatus.BAD_REQUEST,"Invalid position"));
        employee.reassign(department,position);
        try { employees.flush(); }
        catch(DataIntegrityViolationException ex) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,"Assignment conflict");
        }
        audit.record("EMPLOYEE_REASSIGNED",id);
        return EmployeeResponse.from(employee);
    }

    @Transactional
    public EmployeeResponse complete(UUID id) {
        var e=employees.findForUpdateById(id).orElseThrow();
        if (!e.isProvisioned()) audit.record("EMPLOYEE_REGISTERED",id);
        e.markProvisioned();
        return EmployeeResponse.from(e);
    }
    @Transactional
    public EmployeeResponse deactivate(UUID id) {
        var e=employees.findForUpdateById(id).orElseThrow(()->new ResponseStatusException(HttpStatus.NOT_FOUND));
        if (e.isActive()) audit.record("EMPLOYEE_DEACTIVATED",id);
        e.deactivate();
        return EmployeeResponse.from(e);
    }
    @Transactional(readOnly=true)
    public EmployeeResponse get(UUID id) {
        return EmployeeResponse.from(employees.findById(id)
            .orElseThrow(()->new ResponseStatusException(HttpStatus.NOT_FOUND)));
    }
    @Transactional(readOnly=true)
    public AdminSummary summary() {
        return new AdminSummary(employees.countByActiveTrueAndProvisionedTrue(),
            employees.countByActiveTrueAndProvisionedFalse(),employees.countByActiveFalse(),
            departments.countByActiveTrue(),positions.countByActiveTrue());
    }
    @Transactional(readOnly=true)
    public List<EmployeeResponse> list() {
        return employees.findAllByOrderByFullName().stream().map(EmployeeResponse::from).toList();
    }
}
