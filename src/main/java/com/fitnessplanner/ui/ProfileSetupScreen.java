package com.fitnessplanner.ui;

import com.fitnessplanner.model.UserProfile;
import com.fitnessplanner.model.enums.ExperienceLevel;
import com.fitnessplanner.model.enums.SessionDuration;
import com.fitnessplanner.model.enums.TrainingGoal;

import java.util.Arrays;
import java.util.List;
import java.util.Optional;
import java.util.OptionalInt;

/**
 * FR-1.1：引导用户依次选择经验等级、训练目标、每周训练天数和单次课时长度。
 * 任何一步选择退出，整个流程就中止并返回 empty。
 */
public class ProfileSetupScreen {

    private static final List<ExperienceLevel> LEVEL_OPTIONS = Arrays.asList(ExperienceLevel.values());
    private static final List<TrainingGoal> GOAL_OPTIONS = Arrays.asList(TrainingGoal.values());
    private static final List<SessionDuration> DURATION_OPTIONS = Arrays.asList(SessionDuration.values());

    private final ConsoleIO io;
    private final OptionSelector selector;

    public ProfileSetupScreen(ConsoleIO io) {
        this.io = io;
        this.selector = new OptionSelector(io);
    }

    /**
     * 依次询问四项偏好。
     *
     * @return 用户填写完成的档案；中途退出时返回 empty
     */
    public Optional<UserProfile> run() {
        io.println("Answer four questions so we can match you with a training plan.");

        Optional<ExperienceLevel> level =
                selector.select("Step 1/4 - Experience level", LEVEL_OPTIONS);
        if (level.isEmpty()) {
            return Optional.empty();
        }

        Optional<TrainingGoal> goal =
                selector.select("Step 2/4 - Training goal", GOAL_OPTIONS);
        if (goal.isEmpty()) {
            return Optional.empty();
        }

        OptionalInt daysPerWeek = io.readIntInRange("Step 3/4 - Training days per week",
                UserProfile.MIN_DAYS_PER_WEEK, UserProfile.MAX_DAYS_PER_WEEK);
        if (daysPerWeek.isEmpty()) {
            return Optional.empty();
        }

        Optional<SessionDuration> duration =
                selector.select("Step 4/4 - Session duration", DURATION_OPTIONS);
        if (duration.isEmpty()) {
            return Optional.empty();
        }

        return Optional.of(new UserProfile(
                level.get(), goal.get(), daysPerWeek.getAsInt(), duration.get()));
    }
}
