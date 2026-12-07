package com.talentflow.auth_service.repository;

import com.talentflow.auth_service.entities.PasswordResetToken;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;

import java.time.LocalDateTime;
import java.util.Optional;

public interface PasswordResetTokenRepository extends JpaRepository<PasswordResetToken, Long> {
    Optional<PasswordResetToken> findByTokenHashAndUsedFalseAndExpiresAtAfter(String tokenHash, LocalDateTime now);
    void deleteByUserId(Long userId);

    @Modifying
    @Query("update PasswordResetToken p set p.used = true, p.usedAt = :now where p.id = :id and p.used = false and p.expiresAt > :now")
    int consume(Long id, LocalDateTime now);
}
