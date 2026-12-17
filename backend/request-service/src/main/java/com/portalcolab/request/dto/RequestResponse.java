package com.portalcolab.request.dto;

import com.portalcolab.request.domain.*;
import java.time.*;
import java.util.*;

public record RequestResponse(UUID id, UUID employeeId, UUID departmentId,
    RequestType type, RequestStatus status, List<Period> periods, String justification,
    Instant submittedAt, UUID reviewerId, Instant reviewedAt, String opinion) {
    public record Period(LocalDate startDate, LocalDate endDate) {}
    public static RequestResponse from(EmployeeRequest request) {
        return new RequestResponse(request.getId(),request.getEmployeeId(),request.getDepartmentId(),
            request.getType(),request.getStatus(),request.getPeriods().stream()
                .map(p->new Period(p.getStartDate(),p.getEndDate())).toList(),
            request.getJustification(),request.getSubmittedAt(),request.getReviewerId(),
            request.getReviewedAt(),request.getOpinion());
    }
}
