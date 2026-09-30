package com.fitnessplanner.model.enums;

/**
 * 用户的训练目标，共 3 项（FR-1.1）。
 * 与 ExperienceLevel 一起作为计划匹配的输入。
 */
public enum TrainingGoal implements MenuOption {
    BUILD_MUSCLE("BM", "Build Muscle", "Increase muscle size and overall training volume"),
    LOSE_FAT("LF", "Lose Fat", "Reduce body fat while keeping existing muscle"),
    ATHLETIC_PERFORMANCE("AP", "Athletic Performance",
            "Improve strength, speed and sport-specific conditioning");

    private final String code;
    private final String label;
    private final String description;

    TrainingGoal(String code, String label, String description) {
        this.code = code;
        this.label = label;
        this.description = description;
    }

    @Override public String getCode() { return code; }
    @Override public String getLabel() { return label; }
    @Override public String getDescription() { return description; }

    @Override public String toString() { return label; }
}
