package com.japaneselearning.common.scheduling;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;

@Repository
public interface ScheduledJobLockRepository extends JpaRepository<ScheduledJobLock, String> {

    @Modifying
    @Query("UPDATE ScheduledJobLock l " +
           "SET l.lockedUntil = :lockedUntil, " +
           "    l.lockedAt = :now, " +
           "    l.lockedBy = :lockedBy " +
           "WHERE l.jobName = :jobName " +
           "  AND l.lockedUntil <= :now")
    int tryAcquireLock(
            @Param("jobName") String jobName,
            @Param("lockedBy") String lockedBy,
            @Param("now") LocalDateTime now,
            @Param("lockedUntil") LocalDateTime lockedUntil);

    @Modifying
    @Query("UPDATE ScheduledJobLock l " +
           "SET l.lockedUntil = :lockedUntil, " +
           "    l.lastCompletedAt = :completedAt, " +
           "    l.lastStatus = :status, " +
           "    l.lastError = :error " +
           "WHERE l.jobName = :jobName " +
           "  AND l.lockedBy = :lockedBy")
    int completeLock(
            @Param("jobName") String jobName,
            @Param("lockedBy") String lockedBy,
            @Param("lockedUntil") LocalDateTime lockedUntil,
            @Param("completedAt") LocalDateTime completedAt,
            @Param("status") String status,
            @Param("error") String error);
}
