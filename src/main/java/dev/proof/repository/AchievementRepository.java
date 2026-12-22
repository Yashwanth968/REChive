package dev.proof.repository;

import dev.proof.domain.Achievement;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface AchievementRepository extends JpaRepository<Achievement, Long> {
    @EntityGraph(attributePaths = "skills")
    List<Achievement> findAllByStudent_IdOrderByEventDateDescIdDesc(Long studentId);

    @EntityGraph(attributePaths = "skills")
    List<Achievement> findAllByStudent_IdAndEventDateBetweenOrderByEventDateDesc(
            Long studentId, java.time.LocalDate start, java.time.LocalDate end);

    @EntityGraph(attributePaths = "skills")
    Optional<Achievement> findByIdAndStudent_Id(Long id, Long studentId);
}
