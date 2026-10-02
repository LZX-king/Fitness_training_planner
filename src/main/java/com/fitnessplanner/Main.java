package com.fitnessplanner;

import com.fitnessplanner.exception.PlanDataException;
import com.fitnessplanner.model.SelectedPlan;
import com.fitnessplanner.model.TrainingPlan;
import com.fitnessplanner.model.UserProfile;
import com.fitnessplanner.repository.file.CsvPlanRepository;
import com.fitnessplanner.repository.file.FilePlanSelectionStore;
import com.fitnessplanner.service.BodyMetricsAdvisor;
import com.fitnessplanner.service.PlanMatcher;
import com.fitnessplanner.service.TrainingResourceAdvisor;
import com.fitnessplanner.ui.ConsoleIO;
import com.fitnessplanner.ui.PlanListScreen;
import com.fitnessplanner.ui.ProfileSetupScreen;
import com.fitnessplanner.ui.ResourceListScreen;

import java.util.Optional;

/**
 * 程序入口，同时也是各层对象的装配点：
 * 这里new出具体的仓库实现，再注入给服务层与界面层，
 * 上层只依赖接口，换数据来源（Project 2 换成 Derby）时只改这里。
 */
public class Main {

    public static void main(String[] args) {
        ConsoleIO io = new ConsoleIO();

        io.println("==========================================");
        io.println("   Fitness Training Planner - Group 7");
        io.println("==========================================");

        CsvPlanRepository planRepository;
        try {
            planRepository = new CsvPlanRepository();
        } catch (PlanDataException e) {
            io.println();
            io.println("Could not load the preset training plans.");
            io.println("Reason: " + e.getMessage());
            io.println("Check that src/main/resources/data/plans.csv "
                    + "and plan_exercises.csv are present.");
            return;
        }

        FilePlanSelectionStore selectionStore = new FilePlanSelectionStore();
        PlanMatcher matcher = new PlanMatcher(planRepository);
        BodyMetricsAdvisor advisor = new BodyMetricsAdvisor();
        PlanListScreen planListScreen = new PlanListScreen(io, matcher, advisor);
        ResourceListScreen resourceListScreen =
                new ResourceListScreen(io, new TrainingResourceAdvisor());

        printPreviousSelection(io, selectionStore);

        Optional<UserProfile> profile = new ProfileSetupScreen(io).run();
        if (profile.isEmpty()) {
            io.println();
            io.println("Goodbye.");
            return;
        }

        io.printHeading("Your training profile");
        io.println(profile.get().toSummary());
        io.println(String.format("%-17s: %s", "Body metrics", profile.get().getBodyMetrics().toSummary()));

        Optional<TrainingPlan> chosen = planListScreen.run(profile.get());
        if (chosen.isEmpty()) {
            io.println();
            io.println("No plan selected. Goodbye.");
            return;
        }

        saveSelection(io, selectionStore, chosen.get(), profile.get());
        resourceListScreen.run(profile.get());
        io.println();
        io.println("Goodbye.");
    }

    /** 有存档就先打个招呼，让用户知道上次选了什么。 */
    private static void printPreviousSelection(ConsoleIO io, FilePlanSelectionStore store) {
        Optional<SelectedPlan> saved = store.load();
        if (saved.isEmpty()) {
            return;
        }
        io.println();
        io.println("Welcome back. Last time you selected:");
        io.println("  " + saved.get().getPlanName() + " (" + saved.get().getPlanId() + ")");
        io.println("  saved " + saved.get().getFormattedTimestamp());
    }

    private static void saveSelection(ConsoleIO io,
                                      FilePlanSelectionStore store,
                                      TrainingPlan plan,
                                      UserProfile profile) {
        try {
            store.save(SelectedPlan.now(plan, profile.getName()));
            io.printHeading("Plan selected");
            io.println(plan.getLabel());
            io.println(plan.toSummary());
            io.println();
            io.println("Saved to: " + store.getFile().toAbsolutePath());
        } catch (PlanDataException e) {
            io.println();
            io.println("Your plan was selected but could not be saved.");
            io.println("Reason: " + e.getMessage());
        }
    }
}
