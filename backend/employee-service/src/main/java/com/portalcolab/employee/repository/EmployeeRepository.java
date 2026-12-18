package com.portalcolab.employee.repository;

import com.portalcolab.employee.entity.Employee;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.UUID;

public interface EmployeeRepository extends JpaRepository<Employee, UUID> {
    List<Employee> findByDepartmentIdAndProvisionedTrueOrderByFullName(UUID departmentId);
    boolean existsByDepartmentIdAndActiveTrue(UUID departmentId);
    boolean existsByPositionIdAndActiveTrue(UUID positionId);
    java.util.Optional<Employee> findByDepartmentIdAndRoleAndActiveTrueAndProvisionedTrue(UUID departmentId, String role);
    List<Employee> findAllByOrderByFullName();
    long countByActiveTrueAndProvisionedTrue();
    long countByActiveTrueAndProvisionedFalse();
    long countByActiveFalse();
    @org.springframework.data.jpa.repository.Lock(jakarta.persistence.LockModeType.PESSIMISTIC_WRITE)
    java.util.Optional<Employee> findForUpdateById(UUID id);
}
