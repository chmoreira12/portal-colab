package com.portalcolab.request.repository;

import com.portalcolab.request.domain.EmployeeRequest;
import java.util.UUID;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface EmployeeRequestRepository extends JpaRepository<EmployeeRequest, UUID> {
    List<EmployeeRequest> findByEmployeeIdOrderBySubmittedAtDesc(UUID employeeId);
    List<EmployeeRequest> findByRequesterRoleAndStatusOrderBySubmittedAtDesc(String role, com.portalcolab.request.domain.RequestStatus status);
    List<EmployeeRequest> findByEmployeeIdInAndRequesterRoleAndStatusOrderBySubmittedAtDesc(java.util.Collection<UUID> ids, String role, com.portalcolab.request.domain.RequestStatus status);
}
