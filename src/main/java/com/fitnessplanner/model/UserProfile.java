package com.fitnessplanner.model;

import com.fitnessplanner.exception.InvalidInputException;
import com.fitnessplanner.model.enums.ExperienceLevel;
import com.fitnessplanner.model.enums.SessionDuration;
import com.fitnessplanner.model.enums.TrainingGoal;

/**
 * 用户在 FR-1.1 中选定的四项训练偏好。
 * 不可变值对象：计划匹配（FR-1.2）把它当输入读取，不做修改。
 */
public final class UserProfile {

    public static final int MIN_DAYS_PER_WEEK = 1;
    public static final int MAX_DAYS_PER_WEEK = 7;

    private final ExperienceLevel experienceLevel;
    private final TrainingGoal goal;
    private final int daysPerWeek;
    private final SessionDuration sessionDuration;

    public UserProfile(ExperienceLevel experienceLevel,
                       TrainingGoal goal,
                       int daysPerWeek,
                       SessionDuration sessionDuration) {
        if (experienceLevel == null) {
            throw new InvalidInputException("Experience level must not be null.");
        }
        if (goal == null) {
            throw new InvalidInputException("Training goal must not be null.");
        }
        if (sessionDuration == null) {
            throw new InvalidInputException("Session duration must not be null.");
        }
        if (daysPerWeek < MIN_DAYS_PER_WEEK || daysPerWeek > MAX_DAYS_PER_WEEK) {
            throw new InvalidInputException("Training days per week must be between "
                    + MIN_DAYS_PER_WEEK + " and " + MAX_DAYS_PER_WEEK
                    + ", but was " + daysPerWeek + ".");
        }

        this.experienceLevel = experienceLevel;
        this.goal = goal;
        this.daysPerWeek = daysPerWeek;
        this.sessionDuration = sessionDuration;
    }

    public ExperienceLevel getExperienceLevel() { return experienceLevel; }
    public TrainingGoal getGoal() { return goal; }
    public int getDaysPerWeek() { return daysPerWeek; }
    public SessionDuration getSessionDuration() { return sessionDuration; }

    /** 给 CUI 显示用的多行摘要。 */
    public String toSummary() {
        return String.format("Experience level : %s%n"
                        + "Training goal    : %s%n"
                        + "Days per week    : %d%n"
                        + "Session duration : %s",
                experienceLevel.getLabel(),
                goal.getLabel(),
                daysPerWeek,
                sessionDuration.getLabel());
    }

    @Override
    public String toString() {
        return toSummary();
    }
}
