package com.fitnessplanner.model;

import java.util.List;

/**
 * 计划中的一个训练日：日序号、日主题，以及当天要做的动作列表。
 * 不可变值对象。
 */
public final class PlanDay {

    private final int dayNumber;
    private final String theme;
    private final List<Exercise> exercises;

    public PlanDay(int dayNumber, String theme, List<Exercise> exercises) {
        this.dayNumber = dayNumber;
        this.theme = theme;
        this.exercises = List.copyOf(exercises);
    }

    public int getDayNumber() { return dayNumber; }
    public String getTheme() { return theme; }

    /** 当天动作，只读视图。 */
    public List<Exercise> getExercises() { return exercises; }

    /** 当天是否包含高冲击动作。 */
    public boolean hasHighImpactWork() {
        for (Exercise exercise : exercises) {
            if (exercise.isHighImpact()) {
                return true;
            }
        }
        return false;
    }

    /** 形如 "D1 Full Body Basics" 的一行标题。 */
    public String getTitle() {
        return "D" + dayNumber + " " + theme;
    }

    @Override
    public String toString() {
        return getTitle() + " (" + exercises.size() + " exercises)";
    }
}
