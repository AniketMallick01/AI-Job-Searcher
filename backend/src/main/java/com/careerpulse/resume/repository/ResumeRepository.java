package com.careerpulse.resume.repository;

import com.careerpulse.resume.entity.Resume;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface ResumeRepository extends JpaRepository<Resume, Long> {
    List<Resume> findByUserIdOrderByVersionNumberDesc(Long userId);
    Optional<Resume> findByIdAndUserId(Long id, Long userId);
    Optional<Resume> findFirstByUserIdAndActiveTrue(Long userId);

    @Query("SELECT COALESCE(MAX(r.versionNumber), 0) FROM Resume r WHERE r.user.id = :userId")
    int findMaxVersionByUserId(@Param("userId") Long userId);
}
