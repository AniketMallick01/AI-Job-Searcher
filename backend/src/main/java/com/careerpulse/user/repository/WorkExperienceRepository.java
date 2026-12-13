package com.careerpulse.user.repository;

import com.careerpulse.user.entity.WorkExperience;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface WorkExperienceRepository extends JpaRepository<WorkExperience, Long> {
    List<WorkExperience> findByUserIdOrderByStartDateDesc(Long userId);
    Optional<WorkExperience> findByIdAndUserId(Long id, Long userId);
}
