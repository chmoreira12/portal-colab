package com.portalcolab.request.domain;

import jakarta.persistence.*;
import java.time.Instant;
import java.util.*;

@Entity
@Table(name="employee_requests")
public class EmployeeRequest {
    @Id private UUID id;
    @Column(name="employee_id", nullable=false) private UUID employeeId;
    @Column(name="department_id", nullable=false) private UUID departmentId;
    @Column(name="requester_role", nullable=false, length=20) private String requesterRole;
    @Enumerated(EnumType.STRING)
    @Column(nullable=false, length=30) private RequestType type;
    @Enumerated(EnumType.STRING)
    @Column(nullable=false, length=20) private RequestStatus status;
    @Column(length=500) private String justification;
    @Column(name="submitted_at", nullable=false) private Instant submittedAt;
    @Column(name="reviewer_id") private UUID reviewerId;
    @Column(name="reviewed_at") private Instant reviewedAt;
    @Column(length=500) private String opinion;
    @Version private long version;
    @ElementCollection
    @CollectionTable(name="request_periods", joinColumns=@JoinColumn(name="request_id"))
    @OrderColumn(name="period_index")
    private List<RequestPeriod> periods = new ArrayList<>();

    protected EmployeeRequest() {}
    public EmployeeRequest(UUID employeeId, UUID departmentId, String requesterRole, RequestType type,
            List<RequestPeriod> periods, String justification, Instant submittedAt) {
        this.id=UUID.randomUUID();
        this.employeeId=Objects.requireNonNull(employeeId);
        this.departmentId=Objects.requireNonNull(departmentId);
        this.requesterRole=Objects.requireNonNull(requesterRole);
        this.type=Objects.requireNonNull(type);
        this.periods.addAll(periods);
        if (periods.isEmpty()) throw new IllegalArgumentException("Periods required");
        this.justification=justification;
        this.submittedAt=Objects.requireNonNull(submittedAt);
        this.status=RequestStatus.SUBMITTED;
    }
    public String getRequesterRole() { return requesterRole; }
    public void decide(RequestStatus decision, UUID reviewer, String opinion, Instant reviewedAt) {
        if (status!=RequestStatus.SUBMITTED) throw new IllegalStateException("Request already decided");
        if (employeeId.equals(reviewer)) throw new IllegalArgumentException("Self review forbidden");
        if (decision!=RequestStatus.APPROVED && decision!=RequestStatus.REJECTED)
            throw new IllegalArgumentException("Invalid decision");
        if (opinion==null || opinion.isBlank() || opinion.length()>500)
            throw new IllegalArgumentException("Opinion required");
        this.status=decision;
        this.reviewerId=Objects.requireNonNull(reviewer);
        this.opinion=opinion.strip();
        this.reviewedAt=Objects.requireNonNull(reviewedAt);
    }
    public UUID getId() { return id; }
    public UUID getEmployeeId() { return employeeId; }
    public UUID getDepartmentId() { return departmentId; }
    public RequestType getType() { return type; }
    public RequestStatus getStatus() { return status; }
    public List<RequestPeriod> getPeriods() { return List.copyOf(periods); }
    public String getJustification() { return justification; }
    public Instant getSubmittedAt() { return submittedAt; }
    public UUID getReviewerId() { return reviewerId; }
    public Instant getReviewedAt() { return reviewedAt; }
    public String getOpinion() { return opinion; }
}
