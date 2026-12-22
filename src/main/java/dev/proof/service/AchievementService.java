package dev.proof.service;

import dev.proof.domain.Achievement;
import dev.proof.domain.AchievementCategory;
import dev.proof.domain.Evidence;
import dev.proof.domain.Skill;
import dev.proof.domain.StudentAccount;
import dev.proof.repository.AchievementRepository;
import dev.proof.repository.EvidenceRepository;
import dev.proof.repository.SkillRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.time.LocalDate;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

@Service
public class AchievementService {
    private final AchievementRepository achievements;
    private final SkillRepository skills;
    private final EvidenceRepository evidence;
    private final EvidenceStorageService storage;

    public AchievementService(AchievementRepository achievements, SkillRepository skills,
                              EvidenceRepository evidence, EvidenceStorageService storage) {
        this.achievements = achievements;
        this.skills = skills;
        this.evidence = evidence;
        this.storage = storage;
    }

    @Transactional
    public void create(StudentAccount student, String title, AchievementCategory category,
                       LocalDate eventDate, String location, String role, String description,
                       String outcome, String skillsCsv, List<MultipartFile> files) throws IOException {
        Achievement achievement = achievements.save(new Achievement(
                student, title.trim(), category, eventDate, clean(location), clean(role),
                clean(description), clean(outcome)));

        Set<String> requestedSkills = new LinkedHashSet<>();
        for (String rawSkill : skillsCsv.split(",")) {
            String name = rawSkill.trim();
            if (!name.isEmpty()) {
                if (name.length() > 60) {
                    throw new IllegalArgumentException("Skill names must be 60 characters or fewer.");
                }
                requestedSkills.add(name);
            }
        }
        if (requestedSkills.size() > 12) {
            throw new IllegalArgumentException("Add no more than 12 skills to one entry.");
        }

        for (String name : requestedSkills) {
            String normalized = name.toLowerCase(Locale.ROOT);
            Skill skill = skills.findByStudent_IdAndNormalizedName(student.getId(), normalized)
                    .orElseGet(() -> skills.save(new Skill(student, name)));
            achievement.addSkill(skill);
        }

        for (MultipartFile file : files) {
            if (file != null && !file.isEmpty()) {
                EvidenceStorageService.StoredEvidence stored = storage.store(file);
                evidence.save(new Evidence(achievement, stored.originalName(), stored.storageKey(),
                        stored.contentType(), stored.fileSize()));
            }
        }
    }

    private String clean(String value) {
        return StringUtils.hasText(value) ? value.trim() : null;
    }
}
