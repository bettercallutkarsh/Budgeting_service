package com.budgetingapp.repository;

import com.budgetingapp.entity.PasswordResetRequest;
import org.springframework.data.jpa.repository.JpaRepository;
import java.time.Instant;
import java.util.Optional;

public interface PasswordResetRequestRepository extends JpaRepository<PasswordResetRequest, Long> {
    Optional<PasswordResetRequest> findTopByEmailNormalizedOrderByCreatedAtUtcDesc(String emailNormalized);
    long countByEmailNormalizedAndCreatedAtUtcAfter(String emailNormalized, Instant createdAfter);
}
