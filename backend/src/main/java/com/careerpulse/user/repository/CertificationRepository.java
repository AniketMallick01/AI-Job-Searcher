package com.careerpulse.user.repository;

import com.careerpulse.user.entity.Certification;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface CertificationRepository extends JpaRepository<Certification, Long> {
    List<Certification> findByUserIdOrderByIssueDateDesc(Long userId);
    Optional<Certification> findByIdAndUserId(Long id, Long userId);
}
