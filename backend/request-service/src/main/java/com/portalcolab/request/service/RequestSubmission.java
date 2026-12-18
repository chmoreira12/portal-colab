package com.portalcolab.request.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.portalcolab.request.dto.CreateRequest;
import com.portalcolab.request.dto.RequestResponse;
import com.portalcolab.request.integration.CurrentIdentity;
import com.portalcolab.request.repository.EmployeeRequestRepository;
import java.security.MessageDigest;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
public class RequestSubmission {
    private final JdbcTemplate jdbc;
    private final RequestService service;
    private final EmployeeRequestRepository requests;
    private final ObjectMapper json;

    public RequestSubmission(JdbcTemplate jdbc, RequestService service,
                             EmployeeRequestRepository requests, ObjectMapper json) {
        this.jdbc = jdbc;
        this.service = service;
        this.requests = requests;
        this.json = json;
    }

    @Transactional
    public RequestResponse submit(CurrentIdentity identity, String bearer, CreateRequest input, UUID key) {
        byte[] hash = fingerprint(input);
        // A competing insert waits for the first transaction to commit or roll back.
        int reserved = jdbc.update("""
            INSERT INTO request_submissions (employee_id, submission_key, payload_hash)
            VALUES (?, ?, ?) ON CONFLICT (employee_id, submission_key) DO NOTHING
            """, identity.id(), key, hash);
        if (reserved == 1) {
            var result = service.submit(identity, bearer, input);
            jdbc.update("""
                UPDATE request_submissions SET request_id = ?
                WHERE employee_id = ? AND submission_key = ?
                """, result.id(), identity.id(), key);
            return result;
        }

        service.professional(identity, bearer);
        UUID requestId = jdbc.query("""
            SELECT request_id FROM request_submissions
            WHERE employee_id = ? AND submission_key = ? AND payload_hash = ?
            """, rs -> rs.next() ? rs.getObject(1, UUID.class) : null, identity.id(), key, hash);
        if (requestId == null)
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Submission key already used");
        var request = requests.findById(requestId).orElseThrow();
        if (!identity.id().equals(request.getEmployeeId()))
            throw new ResponseStatusException(HttpStatus.FORBIDDEN);
        return RequestResponse.from(request);
    }

    private byte[] fingerprint(CreateRequest input) {
        try {
            return MessageDigest.getInstance("SHA-256").digest(json.writeValueAsBytes(input));
        } catch (java.security.NoSuchAlgorithmException | com.fasterxml.jackson.core.JsonProcessingException ex) {
            throw new IllegalStateException("Cannot fingerprint request", ex);
        }
    }
}
