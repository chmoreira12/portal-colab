package com.portalcolab.notification.integration;

import java.time.Duration;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.*;
import org.springframework.web.server.ResponseStatusException;

@Component
public class IdentityClient {
    private final RestClient client;
    public IdentityClient(@Value("${portal.identity.url:http://localhost:8081}") String url,
            RestClient.Builder builder) {
        var factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(Duration.ofSeconds(2));
        factory.setReadTimeout(Duration.ofSeconds(3));
        client = builder.baseUrl(url).requestFactory(factory).build();
    }
    public CurrentIdentity current(String bearer) {
        try {
            var identity = client.get().uri("/api/auth/me").headers(h -> h.setBearerAuth(bearer))
                .retrieve().body(CurrentIdentity.class);
            if (identity == null || identity.id() == null || identity.email() == null ||
                    !java.util.Set.of("ADMIN","MANAGER","COLLABORATOR").contains(identity.role())) {
                throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, "Invalid identity response");
            }
            return identity;
        } catch (HttpClientErrorException e) {
            if (e.getStatusCode().value() == 401 || e.getStatusCode().value() == 403)
                throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Invalid access token");
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, "Identity service unavailable");
        } catch (RestClientException e) {
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, "Identity service unavailable");
        }
    }
}
