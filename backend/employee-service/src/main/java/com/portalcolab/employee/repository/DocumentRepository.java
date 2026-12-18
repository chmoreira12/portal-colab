package com.portalcolab.employee.repository;

import com.portalcolab.employee.dto.DocumentResponse;
import com.portalcolab.employee.entity.PortalDocument;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface DocumentRepository extends JpaRepository<PortalDocument,UUID> {
    @Query("select new com.portalcolab.employee.dto.DocumentResponse(d.id,d.title,d.sizeBytes,d.publishedAt,d.deactivatedAt) from PortalDocument d where d.deactivatedAt is null order by d.publishedAt desc,d.id desc")
    List<DocumentResponse> published();

    @Query("select new com.portalcolab.employee.dto.DocumentResponse(d.id,d.title,d.sizeBytes,d.publishedAt,d.deactivatedAt) from PortalDocument d order by d.publishedAt desc,d.id desc")
    List<DocumentResponse> allMetadata();

    @Query("select new com.portalcolab.employee.dto.DocumentResponse(d.id,d.title,d.sizeBytes,d.publishedAt,d.deactivatedAt) from PortalDocument d where d.id = :id")
    Optional<DocumentResponse> metadata(@Param("id") UUID id);

    Optional<PortalDocument> findByIdAndDeactivatedAtIsNull(UUID id);

    @Modifying(clearAutomatically=true,flushAutomatically=true)
    @Query("update PortalDocument d set d.deactivatedBy = :author,d.deactivatedAt = :now where d.id = :id and d.deactivatedAt is null")
    int deactivate(@Param("id") UUID id,@Param("author") UUID author,@Param("now") Instant now);
}
