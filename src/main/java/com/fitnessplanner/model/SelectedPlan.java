package com.fitnessplanner.model;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

/**
 * 用户选定的计划，落盘到 data/selected-plan.txt。
 * 只存 planId 与展示用的名称，读取时再通过 PlanRepository 还原成完整的 TrainingPlan，
 * 这样计划数据更新后不会和旧存档对不上。
 */
public final class SelectedPlan {

    private static final DateTimeFormatter TIMESTAMP =
            DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    private final String planId;
    private final String planName;
    private final String userName;
    private final LocalDateTime savedAt;

    public SelectedPlan(String planId, String planName, String userName, LocalDateTime savedAt) {
        this.planId = planId;
        this.planName = planName;
        this.userName = userName;
        this.savedAt = savedAt;
    }

    /** 用当前时间创建一条记录。 */
    public static SelectedPlan now(TrainingPlan plan, String userName) {
        return new SelectedPlan(plan.getId(), plan.getName(), userName, LocalDateTime.now());
    }

    public String getPlanId() { return planId; }
    public String getPlanName() { return planName; }
    public String getUserName() { return userName; }
    public LocalDateTime getSavedAt() { return savedAt; }

    /** 落盘用的一行，例如 "2026-10-01 14:30:05"。 */
    public String getFormattedTimestamp() {
        return savedAt.format(TIMESTAMP);
    }

    @Override
    public String toString() {
        return planName + " (saved " + getFormattedTimestamp() + ")";
    }
}
