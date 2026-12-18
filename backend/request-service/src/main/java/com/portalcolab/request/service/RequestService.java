package com.portalcolab.request.service;

import com.portalcolab.request.domain.*;
import com.portalcolab.request.dto.*;
import com.portalcolab.request.integration.*;
import com.portalcolab.request.repository.EmployeeRequestRepository;
import java.time.*;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
public class RequestService {
    private final EmployeeRequestRepository requests;
    private final EmployeeClient employees;
    private final com.portalcolab.request.event.RequestEvents events;
    public RequestService(EmployeeRequestRepository requests,EmployeeClient employees,
            com.portalcolab.request.event.RequestEvents events) {
        this.requests=requests;
        this.employees=employees;
        this.events=events;
    }
    private EmployeeContext professional(CurrentIdentity identity,String bearer) {
        if (!"MANAGER".equals(identity.role()) && !"COLLABORATOR".equals(identity.role()))
            throw new ResponseStatusException(HttpStatus.FORBIDDEN);
        return employees.current(identity,bearer);
    }
    @Transactional
    public RequestResponse submit(CurrentIdentity identity,String bearer,CreateRequest input) {
        var context=professional(identity,bearer);
        if ("COLLABORATOR".equals(context.role()) && context.managerId()==null)
            throw new ResponseStatusException(HttpStatus.CONFLICT,"Department has no active manager");
        List<RequestPeriod> periods;
        try {
            if(input.type()==RequestType.VACATION) {
                if(input.startDate()!=null || input.endDate()!=null)
                    throw new IllegalArgumentException("Use vacationPeriods for vacation requests");
                periods=RequestRules.vacation(input.vacationPeriods(),LocalDate.now(ZoneId.of("America/Sao_Paulo")));
            } else {
                if(input.vacationPeriods()!=null && !input.vacationPeriods().isEmpty())
                    throw new IllegalArgumentException("Use startDate and endDate for leave requests");
                periods=RequestRules.leave(input.startDate(),input.endDate(),input.justification());
            }
        } catch(IllegalArgumentException ex) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,ex.getMessage());
        }
        var request=new EmployeeRequest(identity.id(),context.departmentId(),context.role(),input.type(),periods,
            input.justification()==null ? null : input.justification().strip(),Instant.now());
        var saved=requests.saveAndFlush(request);
        events.created(saved,context);
        return RequestResponse.from(saved);
    }
    private void authorizeReview(CurrentIdentity identity,String bearer,EmployeeRequest request) {
        if (identity.id().equals(request.getEmployeeId()))
            throw new ResponseStatusException(HttpStatus.FORBIDDEN);
        if ("ADMIN".equals(identity.role()) && "MANAGER".equals(request.getRequesterRole())) return;
        if ("MANAGER".equals(identity.role()) && "COLLABORATOR".equals(request.getRequesterRole())) {
            professional(identity,bearer);
            if (employees.team(bearer).contains(request.getEmployeeId())) return;
        }
        throw new ResponseStatusException(HttpStatus.FORBIDDEN);
    }
    private Set<UUID> managerTeam(CurrentIdentity identity,String bearer) {
        if (!"MANAGER".equals(identity.role())) throw new ResponseStatusException(HttpStatus.FORBIDDEN);
        professional(identity,bearer);
        return employees.team(bearer);
    }
    @Transactional(readOnly=true)
    public List<RequestCount> mineSummary(CurrentIdentity identity,String bearer) {
        professional(identity,bearer);
        return requests.summarizeByEmployee(identity.id());
    }
    @Transactional(readOnly=true)
    public List<RequestCount> receivedSummary(CurrentIdentity identity,String bearer) {
        if ("ADMIN".equals(identity.role())) return requests.summarizeByRole("MANAGER");
        var team=managerTeam(identity,bearer);
        return team.isEmpty() ? List.of() : requests.summarizeByTeam(team,"COLLABORATOR");
    }
    @Transactional(readOnly=true)
    public List<RequestResponse> received(CurrentIdentity identity,String bearer,RequestStatus status) {
        if ("ADMIN".equals(identity.role()))
            return requests.findByRequesterRoleAndStatusOrderBySubmittedAtDesc("MANAGER",status)
                .stream().map(RequestResponse::from).toList();
        var team=managerTeam(identity,bearer);
        if(team.isEmpty()) return List.of();
        return requests.findByEmployeeIdInAndRequesterRoleAndStatusOrderBySubmittedAtDesc(team,"COLLABORATOR",status)
            .stream().map(RequestResponse::from).toList();
    }
    @Transactional
    public RequestResponse review(CurrentIdentity identity,String bearer,java.util.UUID id,ReviewRequest input) {
        var request=requests.findById(id).orElseThrow(()->new ResponseStatusException(HttpStatus.NOT_FOUND));
        authorizeReview(identity,bearer,request);
        try {
            request.decide(input.decision(),identity.id(),input.opinion(),Instant.now());
            var saved=requests.saveAndFlush(request);
            events.reviewed(saved);
            return RequestResponse.from(saved);
        } catch(IllegalStateException | org.springframework.dao.OptimisticLockingFailureException ex) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,"Request already decided or changed");
        } catch(IllegalArgumentException ex) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,ex.getMessage());
        }
    }
    @Transactional(readOnly=true)
    public List<RequestResponse> mine(CurrentIdentity identity,String bearer) {
        professional(identity,bearer);
        return requests.findByEmployeeIdOrderBySubmittedAtDesc(identity.id()).stream()
            .map(RequestResponse::from).toList();
    }
}
