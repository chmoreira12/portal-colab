package com.portalcolab.request.service;

import com.portalcolab.request.domain.*;
import com.portalcolab.request.dto.*;
import com.portalcolab.request.integration.*;
import com.portalcolab.request.repository.EmployeeRequestRepository;
import java.time.*;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
public class RequestService {
    private final EmployeeRequestRepository requests;
    private final EmployeeClient employees;
    public RequestService(EmployeeRequestRepository requests,EmployeeClient employees) {
        this.requests=requests;
        this.employees=employees;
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
        var request=new EmployeeRequest(identity.id(),context.departmentId(),input.type(),periods,
            input.justification()==null ? null : input.justification().strip(),Instant.now());
        return RequestResponse.from(requests.saveAndFlush(request));
    }
    @Transactional(readOnly=true)
    public List<RequestResponse> mine(CurrentIdentity identity,String bearer) {
        professional(identity,bearer);
        return requests.findByEmployeeIdOrderBySubmittedAtDesc(identity.id()).stream()
            .map(RequestResponse::from).toList();
    }
}
