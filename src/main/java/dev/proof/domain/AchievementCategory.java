package dev.proof.domain;

public enum AchievementCategory {
    ACADEMICS("Academics"),
    PROJECT("Projects"),
    COMPETITION("Competitions"),
    CERTIFICATION("Certifications"),
    INTERNSHIP("Internships"),
    EXPERIENCE("Experience"),
    LEADERSHIP("Leadership"),
    ACTIVITY("Activities"),
    OTHER("Other");

    private final String label;

    AchievementCategory(String label) {
        this.label = label;
    }

    public String getLabel() {
        return label;
    }
}
