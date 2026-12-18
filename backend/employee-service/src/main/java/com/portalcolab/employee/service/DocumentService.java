package com.portalcolab.employee.service;

import com.portalcolab.employee.dto.DocumentResponse;
import com.portalcolab.employee.entity.PortalDocument;
import com.portalcolab.employee.integration.CurrentIdentity;
import com.portalcolab.employee.repository.DocumentRepository;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;

@Service
public class DocumentService {
    private final AdminAudit audit;
    private static final long MAX_BYTES=5L*1024*1024;
    private static final byte[] PDF_HEADER="%PDF-".getBytes(StandardCharsets.US_ASCII);
    private final DocumentRepository documents;
    private final EmployeeQueryService employees;
    public DocumentService(DocumentRepository documents,EmployeeQueryService employees,AdminAudit audit) {
        this.audit=audit;
        this.documents=documents;
        this.employees=employees;
    }
    @Transactional(readOnly=true)
    public List<DocumentResponse> published(CurrentIdentity identity) {
        if(!"ADMIN".equals(identity.role())) employees.me(identity);
        return documents.published();
    }
    @Transactional(readOnly=true)
    public List<DocumentResponse> all() { return documents.allMetadata(); }

    @Transactional
    public DocumentResponse publish(String title,MultipartFile file,UUID author) {
        if(title==null || title.isBlank() || title.length()>150 || file.isEmpty())
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"Title and PDF required");
        if(file.getSize()>MAX_BYTES)
            throw new ResponseStatusException(HttpStatus.PAYLOAD_TOO_LARGE,"PDF exceeds size limit");
        byte[] content;
        try { content=file.getBytes(); }
        catch(IOException ex) { throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"Cannot read PDF"); }
        if(content.length>MAX_BYTES)
            throw new ResponseStatusException(HttpStatus.PAYLOAD_TOO_LARGE,"PDF exceeds size limit");
        if(content.length<PDF_HEADER.length ||
            !java.util.Arrays.equals(content,0,PDF_HEADER.length,PDF_HEADER,0,PDF_HEADER.length))
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"PDF header required");
        try (var pdf = org.apache.pdfbox.Loader.loadPDF(content)) {
            if (pdf.isEncrypted() || pdf.getNumberOfPages() < 1)
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Readable PDF required");
        } catch (IOException ex) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Invalid or protected PDF");
        }
        var result=DocumentResponse.from(documents.saveAndFlush(new PortalDocument(title,content,author,Instant.now())));
        audit.record("DOCUMENT_PUBLISHED",result.id());
        return result;
    }
    @Transactional
    public DocumentResponse deactivate(UUID id,UUID author) {
        if (documents.deactivate(id,author,Instant.now())>0) audit.record("DOCUMENT_DEACTIVATED",id);
        return documents.metadata(id).orElseThrow(()->new ResponseStatusException(HttpStatus.NOT_FOUND));
    }
    @Transactional(readOnly=true)
    public byte[] download(UUID id,CurrentIdentity identity) {
        boolean admin="ADMIN".equals(identity.role());
        if(!admin) employees.me(identity);
        var document=(admin ? documents.findById(id) : documents.findByIdAndDeactivatedAtIsNull(id))
            .orElseThrow(()->new ResponseStatusException(HttpStatus.NOT_FOUND));
        return document.getContent();
    }
}
