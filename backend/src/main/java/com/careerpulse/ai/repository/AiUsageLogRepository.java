package com.careerpulse.ai.repository;

import com.careerpulse.ai.entity.AiUsageLog;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

public interface AiUsageLogRepository extends JpaRepository<AiUsageLog, Long> {
    Page<AiUsageLog> findAllByOrderByCreatedAtDesc(Pageable pageable);
    long countByFallbackUsedTrue();
    long countBySuccessTrue();

    @Query("SELECT COALESCE(SUM(a.totalTokens), 0) FROM AiUsageLog a")
    long sumTotalTokens();
}
