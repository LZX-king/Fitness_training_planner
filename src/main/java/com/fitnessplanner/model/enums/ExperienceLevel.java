package com.fitnessplanner.model.enums;

public enum ExperienceLevel implements MenuOption {
    BEGINNER("B", "Beginner", 1, "New to training, or returning after a long break"),
    INTERMEDIATE("I", "Intermediate", 2, "Training consistently for 6 months or more"),
    ADVANCED("A", "Advanced", 3, "Training consistently for 2 years or more");

    private final String code;
    private final String label;
    private final int rank;
    private final String description;

    ExperienceLevel(String code, String label, int rank, String description) {
        this.code = code;
        this.label = label;
        this.rank = rank;
        this.description = description;
    }

    @Override public String getCode() { return code; }
    @Override public String getLabel() { return label; }
    @Override public String getDescription() { return description; }
    public int getRank() { return rank; }

    // 是否达到某等级要求
    public boolean meetsRequirement(ExperienceLevel required) {
        return this.rank >= required.rank;
    }

    @Override public String toString() { return label; }
}