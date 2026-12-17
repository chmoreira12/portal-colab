package com.portalcolab.employee.repository;

import com.portalcolab.employee.entity.Employee;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.UUID;

public interface EmployeeRepository extends JpaRepository<Employee, UUID> {
    List<Employee> findByDepartmentIdAndProvisionedTrueOrderByFullName(UUID departmentId);
    List<Employee> findAllByOrderByFullName();
}
