package dev.proof.service;

import dev.proof.domain.Achievement;
import dev.proof.domain.AchievementCategory;
import dev.proof.domain.Evidence;
import dev.proof.domain.Skill;
import dev.proof.repository.AchievementRepository;
import dev.proof.repository.EvidenceRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.Year;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.TreeSet;
import java.util.stream.Collectors;

@Service
public class DashboardService {
    private static final Map<String, List<String>> ROLE_SKILLS = Map.of(
            "Java Developer", List.of("Java", "OOP", "SQL", "Git", "REST API", "Spring"),
            "Data Analyst", List.of("SQL", "Python", "Statistics", "Excel", "Data Visualization"),
            "Machine Learning Engineer", List.of("Python", "Machine Learning", "Statistics", "SQL", "Deep Learning"),
            "Cloud Engineer", List.of("Linux", "Networking", "Cloud", "Docker", "Git"),
            "Frontend Developer", List.of("HTML", "CSS", "JavaScript", "Accessibility", "Git")
    );

    private final AchievementRepository achievements;
    private final EvidenceRepository evidence;

    public DashboardService(AchievementRepository achievements, EvidenceRepository evidence) {
        this.achievements = achievements;
        this.evidence = evidence;
    }

    @Transactional(readOnly = true)
    public DashboardData dashboard(Long studentId) {
        List<Achievement> records = achievements.findAllByStudent_IdOrderByEventDateDescIdDesc(studentId);
        return buildDashboard(records);
    }

    @Transactional(readOnly = true)
    public DashboardData yearSummary(Long studentId, int year) {
        List<Achievement> records = achievements.findAllByStudent_IdAndEventDateBetweenOrderByEventDateDesc(
                studentId, LocalDate.of(year, 1, 1), LocalDate.of(year, 12, 31));
        return buildDashboard(records);
    }

    public Set<Integer> availableYears(List<Achievement> records) {
        TreeSet<Integer> years = records.stream()
                .map(record -> record.getEventDate().getYear())
                .collect(Collectors.toCollection(TreeSet::new));
        years.add(Year.now().getValue());
        return years.descendingSet();
    }

    @Transactional(readOnly = true)
    public GrowthReplay growthReplay(Long studentId) {
        DashboardData data = dashboard(studentId);
        Map<Integer, List<AchievementView>> byYear = data.records().stream()
                .collect(Collectors.groupingBy(record -> record.eventDate().getYear(), TreeMap::new,
                        Collectors.toList()));
        Set<String> previouslySeenSkills = new TreeSet<>(String.CASE_INSENSITIVE_ORDER);
        List<GrowthYear> years = new ArrayList<>();

        byYear.forEach((year, records) -> {
            List<String> skills = records.stream().flatMap(record -> record.skills().stream())
                    .distinct().sorted(String.CASE_INSENSITIVE_ORDER).toList();
            List<String> newSkills = skills.stream()
                    .filter(skill -> !previouslySeenSkills.contains(skill))
                    .toList();
            previouslySeenSkills.addAll(skills);
            long projectCount = records.stream()
                    .filter(record -> record.category() == AchievementCategory.PROJECT).count();
            long evidenceCount = records.stream().mapToLong(record -> record.evidence().size()).sum();
            List<String> highlights = records.stream().limit(3).map(AchievementView::title).toList();
            years.add(new GrowthYear(year, records.size(), projectCount, evidenceCount,
                    skills, newSkills, highlights));
        });
        return new GrowthReplay(years, data.recordCount(), data.skillStrengths().size());
    }

    public List<String> roleOptions() {
        return List.copyOf(ROLE_SKILLS.keySet());
    }

    public CareerGap careerGap(DashboardData data, String roleName) {
        List<String> requiredSkills = ROLE_SKILLS.getOrDefault(roleName, List.of());
        Map<String, SkillStrength> byName = data.skillStrengths().stream()
                .collect(Collectors.toMap(item -> normalize(item.name()), item -> item));
        List<GapSkill> items = requiredSkills.stream()
                .map(skill -> {
                    SkillStrength strength = byName.get(normalize(skill));
                    return new GapSkill(skill, strength == null ? 0 : strength.score(),
                            strength == null ? 0 : strength.records(), strength == null ? 0 : strength.evidenceFiles());
                })
                .toList();
        long supported = items.stream().filter(item -> item.score() >= 50).count();
        int readiness = items.isEmpty() ? 0 : (int) Math.round(100.0 * supported / items.size());
        return new CareerGap(roleName, items, readiness);
    }

    private DashboardData buildDashboard(List<Achievement> records) {
        List<Long> ids = records.stream().map(Achievement::getId).toList();
        List<Evidence> files = ids.isEmpty() ? List.of() : evidence.findAllByAchievementIdIn(ids);
        Map<Long, List<EvidenceView>> filesByAchievement = new LinkedHashMap<>();
        files.forEach(file -> filesByAchievement.computeIfAbsent(
                file.getAchievement().getId(), unused -> new ArrayList<>()).add(new EvidenceView(
                file.getId(), file.getOriginalName(), file.getFileSize())));

        List<AchievementView> views = records.stream()
                .map(record -> new AchievementView(record, filesByAchievement.getOrDefault(record.getId(), List.of())))
                .toList();

        Map<String, List<Achievement>> bySkill = new LinkedHashMap<>();
        for (Achievement record : records) {
            for (Skill skill : record.getSkills()) {
                bySkill.computeIfAbsent(skill.getName(), unused -> new ArrayList<>()).add(record);
            }
        }

        List<SkillStrength> strengths = bySkill.entrySet().stream()
                .map(entry -> toStrength(entry.getKey(), entry.getValue(), filesByAchievement))
                .sorted(Comparator.comparingInt(SkillStrength::score).reversed()
                        .thenComparing(SkillStrength::name, String.CASE_INSENSITIVE_ORDER))
                .toList();

        Map<AchievementCategory, Long> categoryCounts = new EnumMap<>(AchievementCategory.class);
        records.forEach(record -> categoryCounts.merge(record.getCategory(), 1L, Long::sum));
        long evidenceCount = files.size();
        LocalDate latest = records.stream().map(Achievement::getEventDate).max(LocalDate::compareTo).orElse(null);
        return new DashboardData(views, strengths, categoryCounts, evidenceCount, latest);
    }

    private SkillStrength toStrength(String name, List<Achievement> records,
                                     Map<Long, List<EvidenceView>> filesByAchievement) {
        long fileCount = records.stream()
                .mapToLong(record -> filesByAchievement.getOrDefault(record.getId(), List.of()).size())
                .sum();
        long evidencedRecords = records.stream()
                .filter(record -> !filesByAchievement.getOrDefault(record.getId(), List.of()).isEmpty())
                .count();
        long categories = records.stream().map(Achievement::getCategory).distinct().count();
        LocalDate latest = records.stream().map(Achievement::getEventDate).max(LocalDate::compareTo).orElse(null);

        int score = (int) Math.min(40, records.size() * 10)
                + (int) Math.min(25, evidencedRecords * 10)
                + (int) Math.min(25, categories * 12)
                + recencyPoints(latest);
        return new SkillStrength(name, Math.min(100, score), records.size(), fileCount, latest);
    }

    private int recencyPoints(LocalDate latest) {
        if (latest == null) {
            return 0;
        }
        long days = java.time.temporal.ChronoUnit.DAYS.between(latest, LocalDate.now());
        return days <= 180 ? 10 : days <= 365 ? 5 : 0;
    }

    private String normalize(String value) {
        return value.trim().toLowerCase(java.util.Locale.ROOT);
    }

    public record DashboardData(List<AchievementView> records, List<SkillStrength> skillStrengths,
                               Map<AchievementCategory, Long> categoryCounts, long evidenceCount,
                               LocalDate latestActivity) {
        public long recordCount() {
            return records.size();
        }

        public long evidencedRecordCount() {
            return records.stream().filter(record -> !record.evidence().isEmpty()).count();
        }

        public long projectCount() {
            return categoryCounts.getOrDefault(AchievementCategory.PROJECT, 0L);
        }

        public long internshipCount() {
            return categoryCounts.getOrDefault(AchievementCategory.INTERNSHIP, 0L);
        }

        public long internshipEvidenceCount() {
            return records.stream()
                    .filter(record -> record.category() == AchievementCategory.INTERNSHIP)
                    .mapToLong(record -> record.evidence().size())
                    .sum();
        }

        public List<String> allSkills() {
            return records.stream().flatMap(record -> record.skills().stream())
                    .distinct().sorted(String.CASE_INSENSITIVE_ORDER).toList();
        }
    }

    public record AchievementView(Long id, String title, AchievementCategory category, String categoryLabel,
                                  LocalDate eventDate, String location, String role, String description,
                                  String outcome, List<String> skills, List<EvidenceView> evidence) {
        AchievementView(Achievement record, List<EvidenceView> evidence) {
            this(record.getId(), record.getTitle(), record.getCategory(), record.getCategory().getLabel(),
                    record.getEventDate(), record.getLocation(), record.getRole(), record.getDescription(),
                    record.getOutcome(), record.getSkills().stream().map(Skill::getName).sorted().toList(), evidence);
        }
    }

    public record EvidenceView(Long id, String originalName, long fileSize) {
        public String formattedSize() {
            if (fileSize < 1024) {
                return fileSize + " B";
            }
            if (fileSize < 1024 * 1024) {
                return Math.round(fileSize / 1024.0) + " KB";
            }
            return String.format(java.util.Locale.ROOT, "%.1f MB", fileSize / (1024.0 * 1024));
        }
    }

    public record SkillStrength(String name, int score, long records, long evidenceFiles, LocalDate lastDemonstrated) {
    }

    public record GapSkill(String name, int score, long records, long evidenceFiles) {
        public boolean hasEvidence() {
            return records > 0;
        }
    }

    public record CareerGap(String role, List<GapSkill> skills, int readiness) {
        public long strongCount() {
            return skills.stream().filter(skill -> skill.score() >= 50).count();
        }
    }

    public record GrowthYear(int year, int moments, long projects, long evidenceFiles,
                             List<String> skills, List<String> newSkills, List<String> highlights) {
    }

    public record GrowthReplay(List<GrowthYear> years, long totalMoments, int totalSkills) {
        public int yearCount() {
            return years.size();
        }
    }
}
