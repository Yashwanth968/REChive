package dev.proof.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.JoinTable;
import jakarta.persistence.ManyToMany;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

import java.time.LocalDate;
import java.util.LinkedHashSet;
import java.util.Set;

@Entity
@Table(name = "achievements")
public class Achievement {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "student_id", nullable = false)
    private StudentAccount student;

    @Column(nullable = false, length = 120)
    private String title;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 24)
    private AchievementCategory category;

    @Column(nullable = false)
    private LocalDate eventDate;

    @Column(length = 120)
    private String location;

    @Column(name = "contribution_role", length = 100)
    private String role;

    @Column(length = 2000)
    private String description;

    @Column(length = 240)
    private String outcome;

    @ManyToMany(fetch = FetchType.LAZY)
    @JoinTable(
            name = "achievement_skills",
            joinColumns = @JoinColumn(name = "achievement_id"),
            inverseJoinColumns = @JoinColumn(name = "skill_id")
    )
    private Set<Skill> skills = new LinkedHashSet<>();

    protected Achievement() {
    }

    public Achievement(StudentAccount student, String title, AchievementCategory category, LocalDate eventDate,
                       String location, String role, String description, String outcome) {
        this.student = student;
        this.title = title;
        this.category = category;
        this.eventDate = eventDate;
        this.location = location;
        this.role = role;
        this.description = description;
        this.outcome = outcome;
    }

    public Long getId() {
        return id;
    }

    public Long getStudentId() {
        return student.getId();
    }

    public String getTitle() {
        return title;
    }

    public AchievementCategory getCategory() {
        return category;
    }

    public LocalDate getEventDate() {
        return eventDate;
    }

    public String getLocation() {
        return location;
    }

    public String getRole() {
        return role;
    }

    public String getDescription() {
        return description;
    }

    public String getOutcome() {
        return outcome;
    }

    public Set<Skill> getSkills() {
        return skills;
    }

    public void addSkill(Skill skill) {
        skills.add(skill);
    }
}
