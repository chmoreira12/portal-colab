package com.portalcolab.employee.controller;

import com.portalcolab.employee.dto.DocumentResponse;
import com.portalcolab.employee.integration.CurrentIdentity;
import com.portalcolab.employee.service.DocumentService;
import java.util.List;
import java.util.UUID;
import org.springframework.http.*;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

@RestController
public class DocumentController {
    private final DocumentService service;
    public DocumentController(DocumentService service) { this.service=service; }

    @GetMapping("/api/documents")
    public List<DocumentResponse> published(@AuthenticationPrincipal CurrentIdentity identity) {
        return service.published(identity);
    }
    @GetMapping("/api/admin/documents")
    public List<DocumentResponse> all() { return service.all(); }
    @PostMapping(value="/api/admin/documents",consumes=MediaType.MULTIPART_FORM_DATA_VALUE)
    @ResponseStatus(HttpStatus.CREATED)
    public DocumentResponse publish(@AuthenticationPrincipal CurrentIdentity identity,
        @RequestParam("title") String title,@RequestParam("file") MultipartFile file) {
        return service.publish(title,file,identity.id());
    }
    @PutMapping("/api/admin/documents/{id}/deactivate")
    public DocumentResponse deactivate(@AuthenticationPrincipal CurrentIdentity identity,@PathVariable UUID id) {
        return service.deactivate(id,identity.id());
    }
    @GetMapping("/api/documents/{id}/download")
    public ResponseEntity<byte[]> download(@AuthenticationPrincipal CurrentIdentity identity,@PathVariable UUID id) {
        byte[] content=service.download(id,identity);
        return ResponseEntity.ok().contentType(MediaType.APPLICATION_PDF).contentLength(content.length)
            .cacheControl(CacheControl.noStore())
            .header(HttpHeaders.CONTENT_DISPOSITION,ContentDisposition.attachment().filename("document-"+id+".pdf").build().toString())
            .header("X-Content-Type-Options","nosniff").body(content);
    }
}
