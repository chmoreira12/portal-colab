package com.portalcolab.employee.repository;

import com.portalcolab.employee.entity.Announcement;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface AnnouncementRepository extends JpaRepository<Announcement,UUID> {
    List<Announcement> findByDeactivatedAtIsNullOrderByPublishedAtDescIdDesc();
    List<Announcement> findAllByOrderByPublishedAtDescIdDesc();
    @Modifying(clearAutomatically=true,flushAutomatically=true)
    @Query("update Announcement a set a.deactivatedBy = :author, a.deactivatedAt = :now where a.id = :id and a.deactivatedAt is null")
    int deactivate(@Param("id") UUID id,@Param("author") UUID author,@Param("now") Instant now);
}
