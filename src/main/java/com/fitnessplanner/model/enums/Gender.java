package com.fitnessplanner.model.enums;

/**
 * 用户性别。用于挑选训练指引中的参考数值；
 * 不愿透露时按通用指引处理，不影响流程继续。
 */
public enum Gender implements MenuOption {
    MALE("M", "Male", "Use male reference values for training guidance"),
    FEMALE("F", "Female", "Use female reference values for training guidance"),
    PREFER_NOT_TO_SAY("P", "Prefer Not to Say", "Use general guidance without gender-specific values");

    private final String code;
    private final String label;
    private final String description;

    Gender(String code, String label, String description) {
        this.code = code;
        this.label = label;
        this.description = description;
    }

    @Override public String getCode() { return code; }
    @Override public String getLabel() { return label; }
    @Override public String getDescription() { return description; }

    @Override public String toString() { return label; }
}
