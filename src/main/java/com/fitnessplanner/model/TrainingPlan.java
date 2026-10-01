package com.fitnessplanner.model;

import com.fitnessplanner.model.enums.ExperienceLevel;
import com.fitnessplanner.model.enums.TrainingGoal;

import java.util.List;

/**
 * 一份预设计划。不可变值对象，数据来自 resources/data 下的 CSV。
 * <p>
 * 计划自带 level 与 goal，是 FR-1.2 匹配的主条件；minutes 与 daysPerWeek
 * 参与匹配度排序。
 */
public final class TrainingPlan {

    private final String id;
    private final String name;
    private final ExperienceLevel level;
    private final TrainingGoal goal;
    private final int daysPerWeek;
    private final int minutes;
    private final String setting;
    private final String equipment;
    private final String summary;
    private final List<PlanDay> days;

    public TrainingPlan(String id,
                        String name,
                        ExperienceLevel level,
                        TrainingGoal goal,
                        int daysPerWeek,
                        int minutes,
                        String setting,
                        String equipment,
                        String summary,
                        List<PlanDay> days) {
        this.id = id;
        this.name = name;
        this.level = level;
        this.goal = goal;
        this.daysPerWeek = daysPerWeek;
        this.minutes = minutes;
        this.setting = setting;
        this.equipment = equipment;
        this.summary = summary;
        this.days = List.copyOf(days);
    }

    public String getId() { return id; }
    public String getName() { return name; }
    public ExperienceLevel getLevel() { return level; }
    public TrainingGoal getGoal() { return goal; }
    public int getDaysPerWeek() { return daysPerWeek; }
    public int getMinutes() { return minutes; }
    public String getSetting() { return setting; }
    public String getEquipment() { return equipment; }
    public String getSummary() { return summary; }

    /** 训练日，只读视图。 */
    public List<PlanDay> getDays() { return days; }

    /** 计划里是否安排了高冲击动作（跳跃、冲刺一类）。 */
    public boolean hasHighImpactWork() {
        for (PlanDay day : days) {
            if (day.hasHighImpactWork()) {
                return true;
            }
        }
        return false;
    }

    /** 动作条目总数，用于列表里大致反映训练量。 */
    public int getExerciseCount() {
        int total = 0;
        for (PlanDay day : days) {
            total += day.getExercises().size();
        }
        return total;
    }

    /** 单行识别串，例如 "BM05  Upper Lower Strength 60"。 */
    public String getLabel() {
        return id + "  " + name;
    }

    /** 给 CUI 显示用的多行摘要。 */
    public String toSummary() {
        return String.format("Plan       : %s%n"
                        + "Level      : %s%n"
                        + "Goal       : %s%n"
                        + "Schedule   : %d days/week, %d minutes per session%n"
                        + "Setting    : %s%n"
                        + "Equipment  : %s%n"
                        + "About      : %s",
                name,
                level.getLabel(),
                goal.getLabel(),
                daysPerWeek,
                minutes,
                setting,
                equipment,
                summary);
    }

    @Override
    public String toString() {
        return getLabel();
    }
}
