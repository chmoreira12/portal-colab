package com.portalcolab.employee;

import com.portalcolab.employee.repository.DocumentRepository;
import com.portalcolab.employee.service.DocumentService;
import com.portalcolab.employee.service.EmployeeQueryService;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class DocumentServiceTest {
    @Test void oversizedUploadIsRejectedBeforeReadingOrPersistingBytes() throws Exception {
        var documents=mock(DocumentRepository.class);
        var service=new DocumentService(documents,mock(EmployeeQueryService.class),mock(com.portalcolab.employee.service.AdminAudit.class));
        var upload=mock(MultipartFile.class);
        when(upload.getSize()).thenReturn(5L*1024*1024+1);
        var error=assertThrows(ResponseStatusException.class,()->service.publish("Fictitious file",upload,UUID.randomUUID()));
        assertEquals(HttpStatus.PAYLOAD_TOO_LARGE,error.getStatusCode());
        verify(upload,never()).getBytes();
        verifyNoInteractions(documents);
    }
}
