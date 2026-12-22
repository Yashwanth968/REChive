package dev.proof.repository;

import dev.proof.domain.Evidence;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface EvidenceRepository extends JpaRepository<Evidence, Long> {
    @EntityGraph(attributePaths = "achievement")
    List<Evidence> findAllByAchievementIdIn(List<Long> achievementIds);

    @EntityGraph(attributePaths = "achievement")
    Optional<Evidence> findByIdAndAchievement_Student_Id(Long id, Long studentId);
}
