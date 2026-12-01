package com.japaneselearning.common.audit;

import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;

@Repository
public interface AuditOutboxRepository extends JpaRepository<AuditOutbox, Long> {

    @Query("SELECT o FROM AuditOutbox o WHERE o.status = :status AND o.nextRetryAt <= :now ORDER BY o.nextRetryAt ASC, o.id ASC")
    List<AuditOutbox> findDueOutboxEvents(
            @Param("status") AuditOutboxStatus status,
            @Param("now") LocalDateTime now,
            Pageable pageable);

    long countByStatus(AuditOutboxStatus status);

    @Modifying
    @Query("DELETE FROM AuditOutbox o WHERE o.status = :status AND o.updatedAt < :cutoff")
    int deleteProcessedOlderThan(@Param("status") AuditOutboxStatus status, @Param("cutoff") LocalDateTime cutoff);
}
