package com.fitnessplanner.model.enums;

/**
 * 单次训练课时长度（FR-1.1）。code 直接用分钟数，用户输入 30/45/60/90 即可选中。
 */
public enum SessionDuration implements MenuOption {
    MIN_30("30", "30 minutes", 30, "Short session for busy days"),
    MIN_45("45", "45 minutes", 45, "Standard session, the usual choice"),
    MIN_60("60", "60 minutes", 60, "Full session with room for accessories"),
    MIN_90("90", "90 minutes", 90, "Long session for high-volume training");

    private final String code;
    private final String label;
    private final int minutes;
    private final String description;

    SessionDuration(String code, String label, int minutes, String description) {
        this.code = code;
        this.label = label;
        this.minutes = minutes;
        this.description = description;
    }

    @Override public String getCode() { return code; }
    @Override public String getLabel() { return label; }
    @Override public String getDescription() { return description; }

    /** 课时分钟数，后续计划匹配按这个值比较。 */
    public int getMinutes() { return minutes; }

    @Override public String toString() { return label; }
}
