package com.portalcolab.request.repository;

import com.portalcolab.request.domain.EmployeeRequest;
import java.util.UUID;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface EmployeeRequestRepository extends JpaRepository<EmployeeRequest, UUID> {
    List<EmployeeRequest> findByEmployeeIdOrderBySubmittedAtDesc(UUID employeeId);
}
