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

    @Query("SELECT o.id FROM AuditOutbox o " +
           "WHERE o.status = :status " +
           "  AND o.nextRetryAt <= :now " +
           "  AND (o.leaseExpiresAt IS NULL OR o.leaseExpiresAt <= :now) " +
           "ORDER BY o.nextRetryAt ASC, o.id ASC")
    List<Long> findClaimableOutboxIds(
            @Param("status") AuditOutboxStatus status,
            @Param("now") LocalDateTime now,
            Pageable pageable);

    @Modifying
    @Query("UPDATE AuditOutbox o " +
           "SET o.claimedBy = :instanceId, " +
           "    o.claimedAt = :now, " +
           "    o.leaseExpiresAt = :leaseExpiresAt, " +
           "    o.updatedAt = :now " +
           "WHERE o.id = :id " +
           "  AND o.status = :status " +
           "  AND o.nextRetryAt <= :now " +
           "  AND (o.leaseExpiresAt IS NULL OR o.leaseExpiresAt <= :now)")
    int claimOutboxItem(
            @Param("id") Long id,
            @Param("status") AuditOutboxStatus status,
            @Param("instanceId") String instanceId,
            @Param("now") LocalDateTime now,
            @Param("leaseExpiresAt") LocalDateTime leaseExpiresAt);

    long countByStatus(AuditOutboxStatus status);

    @Modifying
    @Query("DELETE FROM AuditOutbox o WHERE o.status = :status AND o.updatedAt < :cutoff")
    int deleteProcessedOlderThan(@Param("status") AuditOutboxStatus status, @Param("cutoff") LocalDateTime cutoff);
}
