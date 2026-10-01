package com.fitnessplanner.model.enums;

/**
 * 用户的训练目标，共 5 项（FR-1.1）。
 * 与 ExperienceLevel 一起作为计划匹配的输入。
 */
public enum TrainingGoal implements MenuOption {
    PHYSICAL_FITNESS("PF", "Physical Fitness",
            "Improve overall stamina, energy and general health"),
    BUILD_MUSCLE("BM", "Build Muscle",
            "Increase muscle size and overall training volume"),
    FLEXIBILITY("FL", "Flexibility",
            "Improve range of motion, mobility and posture"),
    LOSE_FAT("LF", "Lose Fat",
            "Reduce body fat while keeping existing muscle"),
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
