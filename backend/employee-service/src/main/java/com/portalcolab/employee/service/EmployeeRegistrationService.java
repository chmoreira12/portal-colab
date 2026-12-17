package com.portalcolab.employee.service;

import com.portalcolab.employee.dto.*;
import com.portalcolab.employee.integration.AccountProvisionClient;
import java.nio.charset.StandardCharsets;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

@Service
public class EmployeeRegistrationService {
    private final EmployeeProfileStore profiles;
    private final AccountProvisionClient accounts;
    public EmployeeRegistrationService(EmployeeProfileStore profiles,AccountProvisionClient accounts) {
        this.profiles=profiles; this.accounts=accounts;
    }
    public EmployeeResponse register(CreateEmployeeRequest request,String bearer) {
        if(request.password().getBytes(StandardCharsets.UTF_8).length>72)
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"Password too long");
        EmployeeResponse profile;
        try { profile=profiles.reserve(request); }
        catch(DataIntegrityViolationException ex) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,"Email, CPF, registration or manager already reserved");
        }
        if(profile.provisioned()) return profile;
        accounts.provision(profile.id(),profile.email(),profile.role(),request.password(),bearer);
        return profiles.complete(profile.id());
    }
}
