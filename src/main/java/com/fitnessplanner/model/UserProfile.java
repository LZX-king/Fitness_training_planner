package com.fitnessplanner.model;

import com.fitnessplanner.exception.InvalidInputException;
import com.fitnessplanner.model.enums.ExperienceLevel;
import com.fitnessplanner.model.enums.Gender;
import com.fitnessplanner.model.enums.SessionDuration;
import com.fitnessplanner.model.enums.TrainingGoal;

/**
 * 用户在 FR-1.1 中填写的个人资料与训练偏好。
 * 不可变值对象：计划匹配（FR-1.2）把它当输入读取，不做修改。
 */
public final class UserProfile {

    public static final int MIN_AGE = 13;
    public static final int MAX_AGE = 100;
    public static final int MIN_HEIGHT_CM = 100;
    public static final int MAX_HEIGHT_CM = 250;
    public static final double MIN_WEIGHT_KG = 30.0;
    public static final double MAX_WEIGHT_KG = 300.0;
    public static final int MIN_DAYS_PER_WEEK = 1;
    public static final int MAX_DAYS_PER_WEEK = 7;

    private final String name;
    private final Gender gender;
    private final int age;
    private final int heightCm;
    private final double weightKg;

    private final ExperienceLevel experienceLevel;
    private final TrainingGoal goal;
    private final int daysPerWeek;
    private final SessionDuration sessionDuration;
    private final BodyMetrics bodyMetrics;

    public UserProfile(String name,
                       Gender gender,
                       int age,
                       int heightCm,
                       double weightKg,
                       ExperienceLevel experienceLevel,
                       TrainingGoal goal,
                       int daysPerWeek,
                       SessionDuration sessionDuration) {
        requireText(name, "Name");
        requireValue(gender, "Gender");
        requireValue(experienceLevel, "Experience level");
        requireValue(goal, "Training goal");
        requireValue(sessionDuration, "Session duration");

        requireRange(age, MIN_AGE, MAX_AGE, "Age");
        requireRange(heightCm, MIN_HEIGHT_CM, MAX_HEIGHT_CM, "Height in cm");
        requireRange(weightKg, MIN_WEIGHT_KG, MAX_WEIGHT_KG, "Weight in kg");
        requireRange(daysPerWeek, MIN_DAYS_PER_WEEK, MAX_DAYS_PER_WEEK, "Training days per week");

        this.name = name.trim();
        this.gender = gender;
        this.age = age;
        this.heightCm = heightCm;
        this.weightKg = weightKg;
        this.experienceLevel = experienceLevel;
        this.goal = goal;
        this.daysPerWeek = daysPerWeek;
        this.sessionDuration = sessionDuration;
        this.bodyMetrics = new BodyMetrics(heightCm, weightKg);
    }

    public String getName() { return name; }
    public Gender getGender() { return gender; }
    public int getAge() { return age; }
    public int getHeightCm() { return heightCm; }
    public double getWeightKg() { return weightKg; }

    public ExperienceLevel getExperienceLevel() { return experienceLevel; }
    public TrainingGoal getGoal() { return goal; }
    public int getDaysPerWeek() { return daysPerWeek; }
    public SessionDuration getSessionDuration() { return sessionDuration; }

    /** 由身高体重推导的身体指标，构造时算好，后续读取不再重复计算。 */
    public BodyMetrics getBodyMetrics() { return bodyMetrics; }

    /** 给 CUI 显示用的多行摘要。 */
    public String toSummary() {
        return String.format("Name             : %s%n"
                        + "Gender           : %s%n"
                        + "Age              : %d%n"
                        + "Height           : %d cm%n"
                        + "Weight           : %.1f kg%n"
                        + "Experience level : %s%n"
                        + "Training goal    : %s%n"
                        + "Days per week    : %d%n"
                        + "Session duration : %s",
                name,
                gender.getLabel(),
                age,
                heightCm,
                weightKg,
                experienceLevel.getLabel(),
                goal.getLabel(),
                daysPerWeek,
                sessionDuration.getLabel());
    }

    @Override
    public String toString() {
        return toSummary();
    }

    private static void requireValue(Object value, String field) {
        if (value == null) {
            throw new InvalidInputException(field + " must not be null.");
        }
    }

    private static void requireText(String value, String field) {
        if (value == null || value.isBlank()) {
            throw new InvalidInputException(field + " must not be blank.");
        }
    }

    private static void requireRange(double value, double min, double max, String field) {
        if (value < min || value > max) {
            throw new InvalidInputException(field + " must be between " + format(min)
                    + " and " + format(max) + ", but was " + format(value) + ".");
        }
    }

    /** 整数按整数样式输出，避免出现 "100.0" 这类读数。 */
    private static String format(double value) {
        return value == Math.rint(value) ? String.valueOf((long) value) : String.valueOf(value);
    }
}
