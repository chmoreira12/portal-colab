package com.portalcolab.employee.repository;
import com.portalcolab.employee.entity.Department;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.UUID;
public interface DepartmentRepository extends JpaRepository<Department, UUID> {
    long countByActiveTrue();
}
