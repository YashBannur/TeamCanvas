package com.teamcanvas.auth;

import jakarta.persistence.LockModeType;
import java.time.Instant;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;

public interface EmailLoginCodeRepository extends JpaRepository<EmailLoginCode, Long> {
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    Optional<EmailLoginCode> findTopByUser_IdAndUsedFalseOrderByCreatedAtDesc(Long userId);

    boolean existsByUser_IdAndCreatedAtAfter(Long userId, Instant after);
    void deleteByUser_Id(Long userId);
}
