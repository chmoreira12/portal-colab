package com.portalcolab.identity.service;

import java.time.Duration;
import java.util.UUID;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.*;
import org.springframework.web.server.ResponseStatusException;

@Component
public class EmployeeLinkClient {
    private final RestClient client;
    public record Link(UUID id, String email, String role) {}
    public EmployeeLinkClient(@Value("${portal.employee.url:http://localhost:8082}") String url,
            RestClient.Builder builder) {
        var factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(Duration.ofSeconds(2));
        factory.setReadTimeout(Duration.ofSeconds(3));
        client = builder.baseUrl(url).requestFactory(factory).build();
    }
    public Link get(UUID id, String bearer) {
        try {
            return client.get().uri("/api/admin/employees/{id}/link",id)
                .headers(h -> h.setBearerAuth(bearer)).retrieve().body(Link.class);
        } catch (HttpClientErrorException.NotFound ex) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,"Employee profile missing");
        } catch (RestClientException ex) {
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE,"Employee service unavailable");
        }
    }
}
