package com.portalcolab.request.repository;

import com.portalcolab.request.domain.EmployeeRequest;
import com.portalcolab.request.dto.RequestCount;
import java.util.Collection;
import java.util.UUID;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface EmployeeRequestRepository extends JpaRepository<EmployeeRequest, UUID> {
    List<EmployeeRequest> findByEmployeeIdOrderBySubmittedAtDesc(UUID employeeId);
    List<EmployeeRequest> findByRequesterRoleAndStatusOrderBySubmittedAtDesc(String role, com.portalcolab.request.domain.RequestStatus status);
    List<EmployeeRequest> findByEmployeeIdInAndRequesterRoleAndStatusOrderBySubmittedAtDesc(java.util.Collection<UUID> ids, String role, com.portalcolab.request.domain.RequestStatus status);
    @Query("select new com.portalcolab.request.dto.RequestCount(r.type,r.status,count(r)) from EmployeeRequest r where r.employeeId = :id group by r.type,r.status")
    List<RequestCount> summarizeByEmployee(@Param("id") UUID id);

    @Query("select new com.portalcolab.request.dto.RequestCount(r.type,r.status,count(r)) from EmployeeRequest r where r.requesterRole = :role group by r.type,r.status")
    List<RequestCount> summarizeByRole(@Param("role") String role);

    @Query("select new com.portalcolab.request.dto.RequestCount(r.type,r.status,count(r)) from EmployeeRequest r where r.employeeId in :ids and r.requesterRole = :role group by r.type,r.status")
    List<RequestCount> summarizeByTeam(@Param("ids") Collection<UUID> ids,@Param("role") String role);
}
