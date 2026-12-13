package com.japaneselearning.module_quiz.repository;

import com.japaneselearning.module_quiz.entity.QuizAttempt;
import com.japaneselearning.module_quiz.enums.QuizAttemptStatus;
import jakarta.persistence.LockModeType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Collection;
import java.util.List;
import java.util.Optional;

@Repository
public interface QuizAttemptRepository extends JpaRepository<QuizAttempt, Long> {

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT qa FROM QuizAttempt qa WHERE qa.id = :id")
    Optional<QuizAttempt> findByIdForUpdate(@Param("id") Long id);

    List<QuizAttempt> findByUserIdAndQuizId(Long userId, Long quizId);

    List<QuizAttempt> findByUserId(Long userId);

    @EntityGraph(attributePaths = {"quiz"})
    List<QuizAttempt> findByUserIdOrderByStartedAtDesc(Long userId);

    @EntityGraph(attributePaths = {"quiz"})
    Page<QuizAttempt> findByUserId(Long userId, Pageable pageable);

    long countByUserIdAndQuizId(Long userId, Long quizId);

    @Query("SELECT qa.quiz.id, COUNT(qa) FROM QuizAttempt qa WHERE qa.user.id = :userId AND qa.quiz.id IN :quizIds GROUP BY qa.quiz.id")
    List<Object[]> countAttemptsByUserIdAndQuizIds(@Param("userId") Long userId, @Param("quizIds") Collection<Long> quizIds);

    interface LatestQuizAttemptProjection {
        Long getQuizId();
        Long getAttemptId();
        QuizAttemptStatus getStatus();
        BigDecimal getScore();
        Boolean getPassed();
    }

    @Query("SELECT qa.quiz.id as quizId, qa.id as attemptId, qa.status as status, qa.score as score, qa.passed as passed " +
           "FROM QuizAttempt qa " +
           "WHERE qa.user.id = :userId " +
           "  AND qa.quiz.id IN :quizIds " +
           "  AND qa.id = (" +
           "      SELECT MAX(qa2.id) FROM QuizAttempt qa2 " +
           "      WHERE qa2.user.id = :userId " +
           "        AND qa2.quiz.id = qa.quiz.id " +
           "        AND qa2.startedAt = (" +
           "            SELECT MAX(qa3.startedAt) FROM QuizAttempt qa3 " +
           "            WHERE qa3.user.id = :userId " +
           "              AND qa3.quiz.id = qa.quiz.id" +
           "        )" +
           "  )")
    List<LatestQuizAttemptProjection> findLatestAttemptsByUserIdAndQuizIds(
            @Param("userId") Long userId,
            @Param("quizIds") Collection<Long> quizIds);

    @Deprecated(since = "V26", forRemoval = true)
    @Query("SELECT qa FROM QuizAttempt qa JOIN FETCH qa.quiz WHERE qa.user.id = :userId AND qa.quiz.id IN :quizIds ORDER BY qa.startedAt DESC")
    List<QuizAttempt> findByUserIdAndQuizIdInOrderByStartedAtDesc(@Param("userId") Long userId, @Param("quizIds") Collection<Long> quizIds);

    @Query("SELECT COALESCE(MAX(a.attemptNumber), 0) FROM QuizAttempt a WHERE a.user.id = :userId AND a.quiz.id = :quizId")
    Integer findMaxAttemptNumberByUserIdAndQuizId(@Param("userId") Long userId, @Param("quizId") Long quizId);

    Optional<QuizAttempt> findFirstByUserIdAndQuizIdOrderByStartedAtDesc(Long userId, Long quizId);

    boolean existsByQuizId(Long quizId);

    /**
     * Finds expired IN_PROGRESS attempt IDs ordered by expiration timestamp and ID for bounded processing.
     * Uses composite index (status, expires_at).
     */
    @Query("SELECT qa.id FROM QuizAttempt qa WHERE qa.status = :status AND qa.expiresAt IS NOT NULL AND qa.expiresAt <= :cutoff ORDER BY qa.expiresAt ASC, qa.id ASC")
    List<Long> findExpiredAttemptIds(
            @Param("status") QuizAttemptStatus status,
            @Param("cutoff") LocalDateTime cutoff,
            Pageable pageable
    );

    /**
     * Atomically marks given attempts as EXPIRED if and only if they are still IN_PROGRESS.
     * Multi-instance safe: only one instance successfully transitions each row.
     */
    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query("UPDATE QuizAttempt qa SET qa.status = :expiredStatus WHERE qa.id IN :ids AND qa.status = :inProgressStatus")
    int markAttemptsExpiredByIds(
            @Param("ids") Collection<Long> ids,
            @Param("expiredStatus") QuizAttemptStatus expiredStatus,
            @Param("inProgressStatus") QuizAttemptStatus inProgressStatus
    );

    /**
     * @deprecated Use {@link #findExpiredAttemptIds(QuizAttemptStatus, LocalDateTime, Pageable)}
     * and {@link #markAttemptsExpiredByIds(Collection, QuizAttemptStatus, QuizAttemptStatus)} instead to avoid full scans.
     */
    @Deprecated(since = "V18", forRemoval = true)
    @Query("SELECT qa FROM QuizAttempt qa JOIN FETCH qa.quiz WHERE qa.status = :status AND qa.quiz.timeLimitMinutes IS NOT NULL")
    List<QuizAttempt> findByStatusAndQuizTimeLimitMinutesIsNotNull(@Param("status") QuizAttemptStatus status);
}
