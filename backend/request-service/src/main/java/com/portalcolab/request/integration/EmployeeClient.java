package com.portalcolab.request.integration;

import java.time.Duration;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.*;
import org.springframework.web.server.ResponseStatusException;

@Component
public class EmployeeClient {
    private final RestClient client;
    public EmployeeClient(@Value("${portal.employee.url:http://localhost:8082}") String url,
            RestClient.Builder builder) {
        var factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(Duration.ofSeconds(2));
        factory.setReadTimeout(Duration.ofSeconds(3));
        client = builder.baseUrl(url).requestFactory(factory).build();
    }
    public record TeamMember(java.util.UUID id) {}
    public java.util.Set<java.util.UUID> team(String bearer) {
        try {
            var members=client.get().uri("/api/employees/team").headers(h->h.setBearerAuth(bearer))
                .retrieve().body(TeamMember[].class);
            if(members==null) throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE,"Invalid team response");
            return java.util.Arrays.stream(members).map(TeamMember::id).collect(java.util.stream.Collectors.toSet());
        } catch(RestClientException ex) {
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE,"Employee service unavailable");
        }
    }
    public EmployeeContext current(CurrentIdentity identity, String bearer) {
        try {
            var context=client.get().uri("/api/employees/request-context")
                .headers(h->h.setBearerAuth(bearer)).retrieve().body(EmployeeContext.class);
            if(context==null || !identity.id().equals(context.employeeId())
                || !identity.role().equals(context.role()) || context.departmentId()==null)
                throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE,"Invalid organizational context");
            return context;
        } catch(HttpClientErrorException ex) {
            if(ex.getStatusCode().value()==401 || ex.getStatusCode().value()==403)
                throw new ResponseStatusException(HttpStatus.FORBIDDEN,"Professional access denied");
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE,"Employee service unavailable");
        } catch(RestClientException ex) {
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE,"Employee service unavailable");
        }
    }
}
