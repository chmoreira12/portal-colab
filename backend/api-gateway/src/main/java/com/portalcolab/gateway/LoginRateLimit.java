package com.portalcolab.gateway;

import java.time.Clock;
import java.util.HashMap;
import java.util.Map;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ServerWebExchange;
import org.springframework.web.server.WebFilter;
import org.springframework.web.server.WebFilterChain;
import reactor.core.publisher.Mono;

@Component
public class LoginRateLimit implements WebFilter {
    private final Map<String, Integer> counts = new HashMap<>();
    private final int limit;
    private final Clock clock;
    private long window = -1;

    @Autowired
    public LoginRateLimit(@Value("${portal.login.per-minute:60}") int limit) {
        this(limit, Clock.systemUTC());
    }

    LoginRateLimit(int limit, Clock clock) {
        if (limit < 1) throw new IllegalArgumentException("Login limit must be positive");
        this.limit = limit;
        this.clock = clock;
    }

    private synchronized boolean admit(String peer, long minute) {
        if (minute > window) {
            counts.clear();
            window = minute;
        }
        int used = counts.getOrDefault(peer, 0);
        if (used >= limit || (used == 0 && counts.size() >= 10000)) return false;
        counts.put(peer, used + 1);
        return true;
    }

    @Override
    public Mono<Void> filter(ServerWebExchange exchange, WebFilterChain chain) {
        var request = exchange.getRequest();
        if (request.getMethod() != HttpMethod.POST ||
                !"/api/auth/login".equals(request.getURI().getPath())) return chain.filter(exchange);
        var address = request.getRemoteAddress();
        String peer = address == null ? "unknown" : address.getHostString();
        long seconds = clock.instant().getEpochSecond();
        if (admit(peer, seconds / 60)) return chain.filter(exchange);
        var response = exchange.getResponse();
        response.setStatusCode(HttpStatus.TOO_MANY_REQUESTS);
        response.getHeaders().set("Retry-After", Long.toString(60 - seconds % 60));
        return response.setComplete();
    }
}
