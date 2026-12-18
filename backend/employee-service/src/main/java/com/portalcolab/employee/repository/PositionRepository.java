package com.portalcolab.employee.repository;
import com.portalcolab.employee.entity.Position;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.UUID;
public interface PositionRepository extends JpaRepository<Position, UUID> {
    long countByActiveTrue();
    @org.springframework.data.jpa.repository.Lock(jakarta.persistence.LockModeType.PESSIMISTIC_WRITE)
    java.util.Optional<Position> findForUpdateById(UUID id);
}
