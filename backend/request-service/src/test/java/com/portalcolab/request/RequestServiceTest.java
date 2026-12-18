package com.portalcolab.request;

import com.portalcolab.request.domain.*;
import com.portalcolab.request.dto.*;
import com.portalcolab.request.integration.*;
import com.portalcolab.request.repository.EmployeeRequestRepository;
import com.portalcolab.request.service.RequestService;
import java.time.*;
import java.util.*;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class RequestServiceTest {
    private final EmployeeRequestRepository requests=mock(EmployeeRequestRepository.class);
    private final EmployeeClient employees=mock(EmployeeClient.class);
    private final com.portalcolab.request.event.RequestEvents events=mock(com.portalcolab.request.event.RequestEvents.class);
    private final RequestService service=new RequestService(requests,employees,events);
    private final UUID department=UUID.randomUUID();
    private final CurrentIdentity member=new CurrentIdentity(UUID.randomUUID(),"member@example.test","COLLABORATOR");
    private final CurrentIdentity manager=new CurrentIdentity(UUID.randomUUID(),"manager@example.test","MANAGER");
    private final CurrentIdentity admin=new CurrentIdentity(UUID.randomUUID(),"admin@example.test","ADMIN");
    private final String token="test-token";

    private CreateRequest leave() {
        return new CreateRequest(RequestType.PATERNITY_LEAVE,null,LocalDate.of(2027,1,1),
            LocalDate.of(2027,1,5),"Fictitious leave");
    }
    private EmployeeRequest pending(CurrentIdentity owner) {
        return new EmployeeRequest(owner.id(),department,owner.role(),RequestType.PATERNITY_LEAVE,
            List.of(new RequestPeriod(LocalDate.of(2027,1,1),LocalDate.of(2027,1,5))),
            "Fictitious leave",Instant.now());
    }
    private void context(CurrentIdentity actor,UUID managerId) {
        when(employees.current(actor,token)).thenReturn(new EmployeeContext(actor.id(),department,actor.role(),managerId));
    }
    private void assertStatus(HttpStatus expected,org.junit.jupiter.api.function.Executable action) {
        assertEquals(expected,assertThrows(ResponseStatusException.class,action).getStatusCode());
    }
    @Test void submissionDerivesOwnerAndDepartmentFromServer() {
        context(member,manager.id());
        when(requests.saveAndFlush(any(EmployeeRequest.class))).thenAnswer(i->i.getArgument(0));
        var result=service.submit(member,token,leave());
        assertEquals(member.id(),result.employeeId());
        assertEquals(department,result.departmentId());
        assertEquals(RequestStatus.SUBMITTED,result.status());
    }
    @Test void collaboratorWithoutManagerCannotSubmit() {
        context(member,null);
        assertStatus(HttpStatus.CONFLICT,()->service.submit(member,token,leave()));
        verifyNoInteractions(requests);
    }
    @Test void managerCanSubmitOwnRequest() {
        context(manager,null);
        when(requests.saveAndFlush(any(EmployeeRequest.class))).thenAnswer(i->i.getArgument(0));
        assertEquals(manager.id(),service.submit(manager,token,leave()).employeeId());
    }
    @Test void managerCannotReviewOutsideCurrentTeam() {
        var request=pending(member);
        context(manager,manager.id());
        when(requests.findById(request.getId())).thenReturn(Optional.of(request));
        when(employees.team(token)).thenReturn(Set.of(UUID.randomUUID()));
        assertStatus(HttpStatus.FORBIDDEN,()->service.review(manager,token,request.getId(),
            new ReviewRequest(RequestStatus.APPROVED,"Approved")));
        assertEquals(RequestStatus.SUBMITTED,request.getStatus());
        verify(requests,never()).saveAndFlush(any());
    }
    @Test void administratorCannotReviewCollaborator() {
        var request=pending(member);
        when(requests.findById(request.getId())).thenReturn(Optional.of(request));
        assertStatus(HttpStatus.FORBIDDEN,()->service.review(admin,token,request.getId(),
            new ReviewRequest(RequestStatus.APPROVED,"Approved")));
    }
    @Test void managerCannotReviewOwnRequest() {
        var request=pending(manager);
        when(requests.findById(request.getId())).thenReturn(Optional.of(request));
        assertStatus(HttpStatus.FORBIDDEN,()->service.review(manager,token,request.getId(),
            new ReviewRequest(RequestStatus.APPROVED,"Approved")));
    }
    @Test void administratorReviewsManagerOnlyOnce() {
        var request=pending(manager);
        when(requests.findById(request.getId())).thenReturn(Optional.of(request));
        when(requests.saveAndFlush(request)).thenReturn(request);
        var result=service.review(admin,token,request.getId(),new ReviewRequest(RequestStatus.REJECTED,"Review opinion"));
        assertEquals(RequestStatus.REJECTED,result.status());
        assertEquals(admin.id(),result.reviewerId());
        assertNotNull(result.reviewedAt());
        assertStatus(HttpStatus.CONFLICT,()->service.review(admin,token,request.getId(),
            new ReviewRequest(RequestStatus.APPROVED,"Second opinion")));
    }
    @Test void personalSummaryIsScopedToAuthenticatedProfessional() {
        context(member,manager.id());
        var counts=List.of(new RequestCount(RequestType.VACATION,RequestStatus.SUBMITTED,2));
        when(requests.summarizeByEmployee(member.id())).thenReturn(counts);
        assertEquals(counts,service.mineSummary(member,token));
        verify(requests).summarizeByEmployee(member.id());
        assertStatus(HttpStatus.FORBIDDEN,()->service.mineSummary(admin,token));
    }

    @Test void teamSummaryUsesCurrentTeamAndCollaboratorRole() {
        context(manager,manager.id());
        var team=Set.of(member.id());
        when(employees.team(token)).thenReturn(team);
        var counts=List.of(new RequestCount(RequestType.VACATION,RequestStatus.APPROVED,1));
        when(requests.summarizeByTeam(team,"COLLABORATOR")).thenReturn(counts);
        assertEquals(counts,service.receivedSummary(manager,token));
        verify(requests).summarizeByTeam(team,"COLLABORATOR");
        assertStatus(HttpStatus.FORBIDDEN,()->service.receivedSummary(member,token));
    }

    @Test void emptyTeamDoesNotQueryOtherEmployees() {
        context(manager,manager.id());
        when(employees.team(token)).thenReturn(Set.of());
        assertTrue(service.receivedSummary(manager,token).isEmpty());
        verifyNoInteractions(requests);
    }

    @Test void adminSummaryIncludesManagerRequestsOnly() {
        var counts=List.of(new RequestCount(RequestType.VACATION,RequestStatus.REJECTED,1));
        when(requests.summarizeByRole("MANAGER")).thenReturn(counts);
        assertEquals(counts,service.receivedSummary(admin,token));
        verify(requests).summarizeByRole("MANAGER");
        verifyNoInteractions(employees);
    }
}
