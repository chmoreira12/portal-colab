package com.portalcolab.gateway;

import java.net.InetSocketAddress;
import java.time.Clock;
import java.time.Instant;
import org.junit.jupiter.api.Test;
import org.springframework.http.*;
import org.springframework.mock.http.server.reactive.MockServerHttpRequest;
import org.springframework.mock.web.server.MockServerWebExchange;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class LoginRateLimitTest {
    private final Clock clock = mock(Clock.class);
    private final LoginRateLimit filter = new LoginRateLimit(1, clock);

    private MockServerWebExchange send(HttpMethod method, String path, String host) {
        var request = MockServerHttpRequest.method(method, path)
            .remoteAddress(new InetSocketAddress(host, 1234)).build();
        var exchange = MockServerWebExchange.from(request);
        filter.filter(exchange, current -> {
            current.getResponse().setStatusCode(HttpStatus.OK);
            return current.getResponse().setComplete();
        }).block();
        return exchange;
    }

    @Test void limitsOnlyLoginWithinTheSameMinuteAndPeer() {
        String login = "/api/auth/login";
        when(clock.instant()).thenReturn(Instant.ofEpochSecond(59));
        assertEquals(HttpStatus.OK, send(HttpMethod.OPTIONS, login, "127.0.0.1").getResponse().getStatusCode());
        assertEquals(HttpStatus.OK, send(HttpMethod.POST, login, "127.0.0.1").getResponse().getStatusCode());
        var limited = send(HttpMethod.POST, login, "127.0.0.1").getResponse();
        assertEquals(HttpStatus.TOO_MANY_REQUESTS, limited.getStatusCode());
        assertEquals("1", limited.getHeaders().getFirst("Retry-After"));
        assertEquals(HttpStatus.OK, send(HttpMethod.POST, login, "127.0.0.2").getResponse().getStatusCode());
        assertEquals(HttpStatus.OK, send(HttpMethod.POST, "/api/requests", "127.0.0.1").getResponse().getStatusCode());
        when(clock.instant()).thenReturn(Instant.ofEpochSecond(60));
        assertEquals(HttpStatus.OK, send(HttpMethod.POST, login, "127.0.0.1").getResponse().getStatusCode());
    }
}
