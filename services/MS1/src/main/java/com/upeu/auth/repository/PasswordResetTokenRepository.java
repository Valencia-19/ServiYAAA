package com.upeu.auth.repository;

import com.upeu.auth.entity.PasswordResetToken;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.Instant;
import java.util.Optional;

public interface PasswordResetTokenRepository extends JpaRepository<PasswordResetToken, Long> {
    Optional<PasswordResetToken> findByTokenHash(String tokenHash);

    @Modifying
    @Query("update PasswordResetToken prt set prt.usedAt = :usedAt where prt.authUser.id = :authUserId and prt.usedAt is null")
    int invalidateUnusedByAuthUserId(@Param("authUserId") Long authUserId, @Param("usedAt") Instant usedAt);
}
