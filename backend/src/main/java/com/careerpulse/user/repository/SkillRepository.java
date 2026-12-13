package com.careerpulse.user.repository;

import com.careerpulse.user.entity.Skill;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface SkillRepository extends JpaRepository<Skill, Long> {
    Optional<Skill> findByNormalizedName(String normalizedName);
    List<Skill> findAllByOrderByNameAsc();
}
