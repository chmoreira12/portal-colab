package com.portalcolab.request.controller;

import com.portalcolab.request.dto.*;
import com.portalcolab.request.integration.CurrentIdentity;
import com.portalcolab.request.service.RequestService;
import com.portalcolab.request.service.RequestSubmission;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/requests")
public class RequestController {
    private final RequestService service;
    private final RequestSubmission submissions;
    public RequestController(RequestService service, RequestSubmission submissions) {
        this.service=service;
        this.submissions=submissions;
    }
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public RequestResponse submit(@AuthenticationPrincipal CurrentIdentity identity,
        @RequestHeader(value="Idempotency-Key", required=false) String key,
        @RequestHeader("Authorization") String authorization,@Valid @RequestBody CreateRequest request) {
        String bearer = authorization.substring(7);
        if (key == null) return service.submit(identity,bearer,request);
        if (!key.matches("(?i)[0-9a-f]{8}(-[0-9a-f]{4}){3}-[0-9a-f]{12}"))
            throw new org.springframework.web.server.ResponseStatusException(HttpStatus.BAD_REQUEST);
        return submissions.submit(identity,bearer,request,java.util.UUID.fromString(key));
    }
    @GetMapping("/mine")
    public List<RequestResponse> mine(@AuthenticationPrincipal CurrentIdentity identity,
        @RequestHeader("Authorization") String authorization) {
        return service.mine(identity,authorization.substring(7));
    }
    @GetMapping("/mine/summary")
    public List<RequestCount> mineSummary(@AuthenticationPrincipal CurrentIdentity identity,
        @RequestHeader("Authorization") String authorization) {
        return service.mineSummary(identity,authorization.substring(7));
    }
    @GetMapping("/received/summary")
    public List<RequestCount> receivedSummary(@AuthenticationPrincipal CurrentIdentity identity,
        @RequestHeader("Authorization") String authorization) {
        return service.receivedSummary(identity,authorization.substring(7));
    }
    @GetMapping("/received")
    public List<RequestResponse> received(@AuthenticationPrincipal CurrentIdentity identity,
        @RequestHeader("Authorization") String authorization,
        @RequestParam(defaultValue="SUBMITTED") com.portalcolab.request.domain.RequestStatus status) {
        return service.received(identity,authorization.substring(7),status);
    }
    @PutMapping("/{id}/review")
    public RequestResponse review(@AuthenticationPrincipal CurrentIdentity identity,
        @RequestHeader("Authorization") String authorization,@PathVariable java.util.UUID id,
        @Valid @RequestBody ReviewRequest request) {
        return service.review(identity,authorization.substring(7),id,request);
    }
}
