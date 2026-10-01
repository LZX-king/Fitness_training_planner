package com.fitnessplanner.ui;

import com.fitnessplanner.model.Exercise;
import com.fitnessplanner.model.PlanDay;
import com.fitnessplanner.model.TrainingPlan;
import com.fitnessplanner.model.UserProfile;
import com.fitnessplanner.service.BodyMetricsAdvisor;
import com.fitnessplanner.service.PlanMatcher;
import com.fitnessplanner.service.PlanMatcher.PlanMatch;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * FR-1.2 的计划呈现。
 * <p>
 * 先列出该用户「目标 + 等级」下匹配到的计划（按匹配度排序，首位标为推荐），
 * 用户输入编号可以展开看每个训练日的动作，输入 S+编号则选定该计划。
 * <p>
 * 输入约定与项目其余部分一致：任意提示下输入 Q 退出，返回 empty。
 */
public class PlanListScreen {

    /** 选定计划时在编号前加的前缀，例如 "S2"。 */
    private static final String SELECT_PREFIX = "S";

    private static final int EXERCISE_COLUMN_WIDTH = 32;

    private final ConsoleIO io;
    private final PlanMatcher matcher;
    private final BodyMetricsAdvisor advisor;

    public PlanListScreen(ConsoleIO io, PlanMatcher matcher, BodyMetricsAdvisor advisor) {
        this.io = io;
        this.matcher = matcher;
        this.advisor = advisor;
    }

    /**
     * 展示匹配结果并让用户选定一份计划。
     *
     * @return 用户选定的计划；退出或没有匹配时返回 empty
     */
    public Optional<TrainingPlan> run(UserProfile profile) {
        List<PlanMatch> matches = matcher.match(profile);

        if (matches.isEmpty()) {
            io.printHeading("No matching plans");
            io.println("There is no preset plan for the goal \"" + profile.getGoal().getLabel()
                    + "\" at the level \"" + profile.getExperienceLevel().getLabel() + "\".");
            io.println("Please pick a different goal or experience level.");
            return Optional.empty();
        }

        printMatches(profile, matches);
        printAdvice(profile, matches);
        printDetailHint();

        while (true) {
            Optional<String> input = io.readLine("Your choice");
            if (input.isEmpty()) {
                return Optional.empty();
            }
            String choice = input.get();

            Optional<Integer> selection = parseSelection(choice, matches.size());
            if (selection.isPresent()) {
                return Optional.of(matches.get(selection.get()).getPlan());
            }

            Integer detailIndex = parseDetailIndex(choice, matches.size());
            if (detailIndex != null) {
                printPlanDetail(matches.get(detailIndex).getPlan());
                printDetailHint();
                continue;
            }

            io.println("Invalid input: \"" + choice + "\" is not one of the options above. "
                    + "Enter a number from 1 to " + matches.size() + " to view a plan, "
                    + "or " + SELECT_PREFIX + "<number> to select one.");
        }
    }

    private void printMatches(UserProfile profile, List<PlanMatch> matches) {
        io.printHeading(String.format("Plans matched to %s at %s level",
                profile.getGoal().getLabel(), profile.getExperienceLevel().getLabel()));
        io.println(String.format("Based on your %d-day, %d-minute sessions. "
                        + "The top match is marked as recommended.",
                profile.getDaysPerWeek(), profile.getSessionDuration().getMinutes()));

        for (int i = 0; i < matches.size(); i++) {
            TrainingPlan plan = matches.get(i).getPlan();
            io.println();
            io.println(String.format("  [%d] %s%s",
                    i + 1,
                    plan.getLabel(),
                    i == 0 ? "   <- Recommended" : ""));
            io.println(String.format("      %d min | %d days/week | %s | %d exercises",
                    plan.getMinutes(), plan.getDaysPerWeek(), plan.getSetting(), plan.getExerciseCount()));
            io.println("      Equipment: " + plan.getEquipment());
            io.println("      " + plan.getSummary());
        }
        io.println();
    }

    private void printAdvice(UserProfile profile, List<PlanMatch> matches) {
        List<TrainingPlan> candidates = new ArrayList<>();
        for (PlanMatch match : matches) {
            candidates.add(match.getPlan());
        }

        io.printHeading("What this means for you");
        for (String note : advisor.advise(profile, matches.get(0).getPlan(), candidates)) {
            io.println("  * " + note);
        }
        io.println();
    }

    private void printDetailHint() {
        io.println("Enter a number to view that plan's daily exercises, "
                + SELECT_PREFIX + "<number> to select one (for example "
                + SELECT_PREFIX + "1).");
    }

    /** 展开某个计划的每日动作。 */
    private void printPlanDetail(TrainingPlan plan) {
        io.printHeading(plan.getLabel());
        io.println(plan.toSummary());

        for (PlanDay day : plan.getDays()) {
            io.println();
            io.println(day.getTitle());

            List<Exercise> exercises = day.getExercises();
            for (int i = 0; i < exercises.size(); i++) {
                Exercise exercise = exercises.get(i);
                io.println(String.format("  %2d. %-" + EXERCISE_COLUMN_WIDTH + "s %s",
                        i + 1, exercise.getName(), exercise.getDosage()));
                if (!exercise.getNote().isBlank()) {
                    io.println("      note: " + exercise.getNote());
                }
            }
        }
        io.println();
    }

    /**
     * 解析形如 "S2" 的选定输入。
     *
     * @return 计划在列表中的下标（从 0 起）；不是选定指令时返回 empty
     */
    private Optional<Integer> parseSelection(String input, int count) {
        if (input.length() < 2 || !input.regionMatches(true, 0, SELECT_PREFIX, 0, 1)) {
            return Optional.empty();
        }
        Integer index = parseIndex(input.substring(1), count);
        return Optional.ofNullable(index);
    }

    /**
     * 解析形如 "2" 的查看输入。
     *
     * @return 计划在列表中的下标（从 0 起）；不是纯编号时返回 null
     */
    private Integer parseDetailIndex(String input, int count) {
        return parseIndex(input, count);
    }

    /** 把 1 起算的编号转成 0 起算的下标，超出范围或非数字时返回 null。 */
    private static Integer parseIndex(String text, int count) {
        try {
            int number = Integer.parseInt(text.trim());
            if (number < 1 || number > count) {
                return null;
            }
            return number - 1;
        } catch (NumberFormatException e) {
            return null;
        }
    }
}
