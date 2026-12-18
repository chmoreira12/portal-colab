package com.portalcolab.employee.integration;

import java.time.Duration;
import java.util.UUID;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.*;
import org.springframework.web.server.ResponseStatusException;

@Component
public class AccountProvisionClient {
    private final RestClient client;
    private record Request(String email,String role,String password) {}
    public AccountProvisionClient(@Value("${portal.identity.url:http://localhost:8081}") String url,
            RestClient.Builder builder) {
        var factory=new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(Duration.ofSeconds(2));
        factory.setReadTimeout(Duration.ofSeconds(10));
        client=builder.baseUrl(url).requestFactory(factory).build();
    }
    public void deactivate(UUID id,String bearer) {
        try {
            client.put().uri("/api/internal/accounts/{id}/deactivate",id)
                .headers(h->h.setBearerAuth(bearer)).retrieve().toBodilessEntity();
        } catch(HttpClientErrorException.NotFound ex) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,"Account not yet provisioned");
        } catch(RestClientException ex) {
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE,"Account deactivation unavailable; retry");
        }
    }
    public void provision(UUID id,String email,String role,String password,String bearer) {
        try {
            var account=client.put().uri("/api/internal/accounts/{id}",id)
                .headers(h->h.setBearerAuth(bearer)).body(new Request(email,role,password))
                .retrieve().body(CurrentIdentity.class);
            if(account==null || !id.equals(account.id()) || !email.equals(account.email()) || !role.equals(account.role()))
                throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE,"Invalid account response");
        } catch(HttpClientErrorException.Conflict ex) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,"Account conflict; registration remains pending");
        } catch(RestClientException ex) {
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE,"Account provisioning unavailable; retry same registration ID");
        }
    }
}
