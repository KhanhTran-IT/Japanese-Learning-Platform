package com.japaneselearning.module_auth.repository;

import com.japaneselearning.module_auth.entity.RefreshToken;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.Collection;
import java.util.List;
import java.util.Optional;

@Repository
public interface RefreshTokenRepository extends JpaRepository<RefreshToken, Long> {

    Optional<RefreshToken> findByTokenHash(String tokenHash);

    Optional<RefreshToken> findByToken(String token);

    @Modifying(clearAutomatically = true, flushAutomatically = true)
    void deleteByUser_Id(Long userId);

    @Modifying(flushAutomatically = true)
    @Query("UPDATE RefreshToken r SET r.revoked = true " +
           "WHERE r.id = :id " +
           "  AND (r.revoked = false OR r.revoked IS NULL) " +
           "  AND r.expiredAt >= :now")
    int consumeActiveToken(@Param("id") Long id, @Param("now") LocalDateTime now);

    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query("UPDATE RefreshToken r SET r.revoked = true WHERE r.user.id = :userId AND (r.revoked = false OR r.revoked IS NULL)")
    int revokeAllByUserId(@Param("userId") Long userId);

    /**
     * @deprecated Use bounded indexed batch deletion via
     * {@link #findExpiredTokenIds(LocalDateTime, Pageable)},
     * {@link #findRevokedTokenIds(Pageable)}, and
     * {@link #deleteBatchByIdsIfEligible(Collection, LocalDateTime)}.
     */
    @Deprecated(forRemoval = true)
    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query("DELETE FROM RefreshToken r WHERE r.expiredAt < :now OR r.revoked = true")
    int deleteExpiredOrRevoked(@Param("now") LocalDateTime now);

    /**
     * Indexed covering scan for expired refresh token IDs using {@code idx_refresh_tokens_expired_at}.
     */
    @Query("SELECT r.id FROM RefreshToken r WHERE r.expiredAt < :now ORDER BY r.expiredAt ASC, r.id ASC")
    List<Long> findExpiredTokenIds(@Param("now") LocalDateTime now, Pageable pageable);

    /**
     * Indexed covering scan for revoked refresh token IDs using {@code idx_refresh_tokens_revoked}.
     */
    @Query("SELECT r.id FROM RefreshToken r WHERE r.revoked = true ORDER BY r.id ASC")
    List<Long> findRevokedTokenIds(Pageable pageable);

    /**
     * Primary-key batch deletion with defense-in-depth eligibility predicate so active tokens
     * ({@code (revoked = false OR revoked IS NULL) AND expiredAt >= :now}) are never deleted.
     */
    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query("DELETE FROM RefreshToken r WHERE r.id IN :ids AND (r.expiredAt < :now OR r.revoked = true)")
    int deleteBatchByIdsIfEligible(@Param("ids") Collection<Long> ids, @Param("now") LocalDateTime now);

    List<RefreshToken> findAllByUserId(Long userId);

    long countByUserIdAndRevokedFalseAndExpiredAtAfter(Long userId, LocalDateTime now);
}

