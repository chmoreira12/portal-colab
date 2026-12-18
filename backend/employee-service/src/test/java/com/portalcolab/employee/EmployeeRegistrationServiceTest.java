package com.portalcolab.employee;

import com.portalcolab.employee.dto.*;
import com.portalcolab.employee.integration.AccountProvisionClient;
import com.portalcolab.employee.service.*;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.http.HttpStatus;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class EmployeeRegistrationServiceTest {
    private final EmployeeProfileStore profiles = mock(EmployeeProfileStore.class);
    private final AccountProvisionClient accounts = mock(AccountProvisionClient.class);
    private final EmployeeRegistrationService service = new EmployeeRegistrationService(profiles, accounts);
    private final UUID id = UUID.randomUUID();
    private final UUID department = UUID.randomUUID();
    private final UUID position = UUID.randomUUID();
    private final CreateEmployeeRequest request = new CreateEmployeeRequest(id, "sample@example.test",
        "Sample", "00000000000", "SAMPLE", "COLLABORATOR", department, position, "test-only-password");

    private EmployeeResponse profile(boolean complete) {
        return new EmployeeResponse(id, request.email(), request.fullName(), request.cpf(),
            request.registration(), request.role(), department, "Engineering", position, "Analyst", complete, true);
    }

    @Test
    void completedRegistrationDoesNotProvisionAgain() {
        var completed = profile(true);
        when(profiles.reserve(request)).thenReturn(completed);
        assertEquals(completed, service.register(request, "test-token"));
        verifyNoInteractions(accounts);
        verify(profiles, never()).complete(id);
    }

    @Test
    void failedRemoteCallLeavesProfilePendingAndAllowsRetry() {
        when(profiles.reserve(request)).thenReturn(profile(false));
        when(profiles.complete(id)).thenReturn(profile(true));
        doThrow(new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE))
            .doNothing().when(accounts).provision(id, request.email(), request.role(), request.password(), "test-token");

        assertThrows(ResponseStatusException.class, () -> service.register(request, "test-token"));
        verify(profiles, never()).complete(id);
        assertTrue(service.register(request, "test-token").provisioned());
        verify(accounts, times(2)).provision(id, request.email(), request.role(), request.password(), "test-token");
        verify(profiles).complete(id);
    }
    @Test void pendingProfileCannotBeDeactivated() {
        when(profiles.get(id)).thenReturn(profile(false));
        var error=assertThrows(ResponseStatusException.class,()->service.deactivate(id,"test-token"));
        assertEquals(HttpStatus.CONFLICT,error.getStatusCode());
        verifyNoInteractions(accounts);
        verify(profiles,never()).deactivate(id);
    }

    @Test void identityFailureLeavesProfileActiveForRetry() {
        when(profiles.get(id)).thenReturn(profile(true));
        doThrow(new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE))
            .doNothing().when(accounts).deactivate(id,"test-token");
        assertThrows(ResponseStatusException.class,()->service.deactivate(id,"test-token"));
        verify(profiles,never()).deactivate(id);
        clearInvocations(accounts,profiles);
        service.deactivate(id,"test-token");
        var order=inOrder(accounts,profiles);
        order.verify(accounts).deactivate(id,"test-token");
        order.verify(profiles).deactivate(id);
    }

    @Test void repeatedDeactivationDoesNotCallIdentityAgain() {
        var inactive=new EmployeeResponse(id,request.email(),request.fullName(),request.cpf(),
            request.registration(),request.role(),department,"Engineering",position,"Analyst",true,false);
        when(profiles.get(id)).thenReturn(inactive);
        assertEquals(inactive,service.deactivate(id,"test-token"));
        verifyNoInteractions(accounts);
        verify(profiles,never()).deactivate(id);
    }
}
