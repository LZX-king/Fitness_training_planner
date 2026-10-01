package com.fitnessplanner.ui;

import com.fitnessplanner.model.UserProfile;
import com.fitnessplanner.model.enums.ExperienceLevel;
import com.fitnessplanner.model.enums.Gender;
import com.fitnessplanner.model.enums.SessionDuration;
import com.fitnessplanner.model.enums.TrainingGoal;

import java.util.Arrays;
import java.util.List;
import java.util.Optional;
import java.util.OptionalDouble;
import java.util.OptionalInt;

/**
 * FR-1.1：分两段收集用户信息。
 * 先问个人资料（称呼、性别、身高、体重、年龄），再问训练偏好（等级、目标、每周天数、课时）。
 * 任何一步选择退出，整个流程就中止并返回 empty。
 */
public class ProfileSetupScreen {

    private static final List<Gender> GENDER_OPTIONS = Arrays.asList(Gender.values());
    private static final List<ExperienceLevel> LEVEL_OPTIONS = Arrays.asList(ExperienceLevel.values());
    private static final List<TrainingGoal> GOAL_OPTIONS = Arrays.asList(TrainingGoal.values());
    private static final List<SessionDuration> DURATION_OPTIONS = Arrays.asList(SessionDuration.values());

    private static final int TOTAL_STEPS = 9;

    private final ConsoleIO io;
    private final OptionSelector selector;

    public ProfileSetupScreen(ConsoleIO io) {
        this.io = io;
        this.selector = new OptionSelector(io);
    }

    /**
     * 依次询问个人资料与训练偏好。
     *
     * @return 用户填写完成的档案；中途退出时返回 empty
     */
    public Optional<UserProfile> run() {
        io.println("Answer a few questions so we can match you with a training plan.");

        io.printHeading("About you");

        Optional<String> name = io.readNonBlankLine(step(1) + " - What should we call you?");
        if (name.isEmpty()) {
            return Optional.empty();
        }

        Optional<Gender> gender = selector.select(step(2) + " - Gender", GENDER_OPTIONS);
        if (gender.isEmpty()) {
            return Optional.empty();
        }

        OptionalInt heightCm = io.readIntInRange(step(3) + " - Height in cm",
                UserProfile.MIN_HEIGHT_CM, UserProfile.MAX_HEIGHT_CM);
        if (heightCm.isEmpty()) {
            return Optional.empty();
        }

        OptionalDouble weightKg = io.readDoubleInRange(step(4) + " - Weight in kg",
                UserProfile.MIN_WEIGHT_KG, UserProfile.MAX_WEIGHT_KG);
        if (weightKg.isEmpty()) {
            return Optional.empty();
        }

        OptionalInt age = io.readIntInRange(step(5) + " - Age in years",
                UserProfile.MIN_AGE, UserProfile.MAX_AGE);
        if (age.isEmpty()) {
            return Optional.empty();
        }

        io.printHeading("Your training preferences");

        Optional<ExperienceLevel> level = selector.select(step(6) + " - Experience level", LEVEL_OPTIONS);
        if (level.isEmpty()) {
            return Optional.empty();
        }

        Optional<TrainingGoal> goal = selector.select(step(7) + " - Training goal", GOAL_OPTIONS);
        if (goal.isEmpty()) {
            return Optional.empty();
        }

        OptionalInt daysPerWeek = io.readIntInRange(step(8) + " - Training days per week",
                UserProfile.MIN_DAYS_PER_WEEK, UserProfile.MAX_DAYS_PER_WEEK);
        if (daysPerWeek.isEmpty()) {
            return Optional.empty();
        }

        Optional<SessionDuration> duration = selector.select(step(9) + " - Session duration", DURATION_OPTIONS);
        if (duration.isEmpty()) {
            return Optional.empty();
        }

        return Optional.of(new UserProfile(
                name.get(),
                gender.get(),
                age.getAsInt(),
                heightCm.getAsInt(),
                weightKg.getAsDouble(),
                level.get(),
                goal.get(),
                daysPerWeek.getAsInt(),
                duration.get()));
    }

    private static String step(int number) {
        return "Step " + number + "/" + TOTAL_STEPS;
    }
}
