package dev.proof.repository;

import dev.proof.domain.Skill;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface SkillRepository extends JpaRepository<Skill, Long> {
    Optional<Skill> findByStudent_IdAndNormalizedName(Long studentId, String normalizedName);
}
