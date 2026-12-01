package com.fitnessplanner;

import com.fitnessplanner.exception.InvalidInputException;
import com.fitnessplanner.exception.PlanDataException;
import com.fitnessplanner.gui.GuiLauncher;
import com.fitnessplanner.model.SelectedPlan;
import com.fitnessplanner.model.TrainingPlan;
import com.fitnessplanner.model.UserProfile;
import com.fitnessplanner.repository.file.CsvPlanRepository;
import com.fitnessplanner.repository.file.FilePlanSelectionStore;
import com.fitnessplanner.repository.file.FileTrainingSessionStore;
import com.fitnessplanner.service.BodyMetricsAdvisor;
import com.fitnessplanner.service.DietTipProvider;
import com.fitnessplanner.service.PlanMatcher;
import com.fitnessplanner.service.TrainingFeedbackService;
import com.fitnessplanner.service.TrainingLogService;
import com.fitnessplanner.service.TrainingResourceAdvisor;
import com.fitnessplanner.ui.ConsoleIO;
import com.fitnessplanner.ui.DietTipScreen;
import com.fitnessplanner.ui.PlanListScreen;
import com.fitnessplanner.ui.ProfileSetupScreen;
import com.fitnessplanner.ui.TrainingFeedbackScreen;
import com.fitnessplanner.ui.TrainingLogScreen;
import com.fitnessplanner.ui.ResourceListScreen;

import java.util.Optional;

/**
 * 程序入口，同时也是各层对象的装配点：
 * 这里new出具体的仓库实现，再注入给服务层与界面层，
 * 上层只依赖接口，换数据来源（Project 2 换成 Derby）时只改这里。
 * <p>
 * 默认启动 Swing 图形界面；加 --cui 参数时运行原来的控制台流程：
 * 选择/更换计划、记录训练、查看历史、更正记录、
 * 查看饮食提示和训练创作者资源。
 * 所有选项共用同一个 ConsoleIO 和同一组服务与界面对象；
 * 任何一步取消都回到主菜单，在主菜单输入 Q 或输入流结束才退出。
 */
public class Main {

    public static void main(String[] args) {
        if (hasArgument(args, "--cui")) {
            runConsole();
        } else {
            GuiLauncher.launch();
        }
    }

    private static boolean hasArgument(String[] args, String expected) {
        for (String arg : args) {
            if (expected.equalsIgnoreCase(arg)) {
                return true;
            }
        }
        return false;
    }

    private static void runConsole() {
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

        FileTrainingSessionStore sessionStore = new FileTrainingSessionStore();
        TrainingLogService logService = new TrainingLogService(planRepository, selectionStore, sessionStore);
        TrainingFeedbackScreen feedbackScreen =
                new TrainingFeedbackScreen(io, logService, new TrainingFeedbackService());
        TrainingLogScreen logScreen = new TrainingLogScreen(io, logService, feedbackScreen);
        DietTipScreen dietTipScreen = new DietTipScreen(io, logService, new DietTipProvider());

        printPreviousSelection(io, selectionStore);

        while (true) {
            printMainMenu(io);
            Optional<String> input = io.readLine("Your choice");
            if (input.isEmpty()) {
                // 输入 Q / quit，或输入流结束
                break;
            }

            switch (input.get()) {
                case "1" -> choosePlan(io, planListScreen, selectionStore, resourceListScreen);
                case "2" -> logScreen.recordSession();
                case "3" -> logScreen.showHistory();
                case "4" -> logScreen.correctSession();
                case "5" -> dietTipScreen.showTips();
                case "6" -> showResources(io, resourceListScreen, logService);
                default -> io.println("Invalid input: \"" + input.get() + "\" is not one of the options above. "
                        + "Please enter 1, 2, 3, 4, 5, 6 or " + ConsoleIO.QUIT_KEY + ".");
            }
        }

        io.println();
        io.println("Goodbye.");
    }

    private static void printMainMenu(ConsoleIO io) {
        io.printHeading("Main menu");
        io.println("  1. Choose or change training plan");
        io.println("  2. Record a training session");
        io.println("  3. View training history");
        io.println("  4. Correct a training session");
        io.println("  5. View diet tips");
        io.println("  6. View YouTube training creators");
        io.println("  " + ConsoleIO.QUIT_KEY + ". Quit");
    }

    /**
     * 选项 1：复用资料收集与计划选择流程，成功后保存为当前选定计划。
     * 中途退出时不保存，直接回到主菜单。
     */
    private static void choosePlan(ConsoleIO io, PlanListScreen planListScreen,
                                   FilePlanSelectionStore selectionStore,
                                   ResourceListScreen resourceListScreen) {
        Optional<UserProfile> profile = new ProfileSetupScreen(io).run();
        if (profile.isEmpty()) {
            io.println();
            io.println("Plan selection cancelled.");
            return;
        }

        io.printHeading("Your training profile");
        io.println(profile.get().toSummary());
        io.println(String.format("%-17s: %s", "Body metrics", profile.get().getBodyMetrics().toSummary()));

        Optional<TrainingPlan> chosen = planListScreen.run(profile.get());
        if (chosen.isEmpty()) {
            io.println();
            io.println("Plan selection cancelled.");
            return;
        }

        if (saveSelection(io, selectionStore, chosen.get(), profile.get())) {
            resourceListScreen.run(profile.get());
        }
    }

    /** 让用户在重启后也能按已选计划的目标和等级查看创作者资源。 */
    private static void showResources(ConsoleIO io, ResourceListScreen resourceListScreen,
                                      TrainingLogService logService) {
        try {
            resourceListScreen.run(logService.getSelectedPlan());
        } catch (InvalidInputException | PlanDataException e) {
            io.println();
            io.println("Could not show training creators.");
            io.println("Reason: " + e.getMessage());
        }
    }

    /**
     * 有存档就先打个招呼，让用户知道上次选了什么。
     * 存档损坏时只说明原因并继续进入主菜单，不自动删除、重置或覆盖那个文件。
     */
    private static void printPreviousSelection(ConsoleIO io, FilePlanSelectionStore store) {
        Optional<SelectedPlan> saved;
        try {
            saved = store.load();
        } catch (PlanDataException e) {
            io.println();
            io.println("Could not read your saved plan selection.");
            io.println("Reason: " + e.getMessage());
            io.println("The file was left unchanged; choose option 1 to select a plan.");
            return;
        }
        if (saved.isEmpty()) {
            return;
        }
        io.println();
        io.println("Welcome back. Last time you selected:");
        io.println("  " + saved.get().getPlanName() + " (" + saved.get().getPlanId() + ")");
        io.println("  saved " + saved.get().getFormattedTimestamp());
    }

    /**
     * 保存选定计划；失败时只显示原因，不显示成功信息。
     *
     * @return 保存成功时为 true
     */
    private static boolean saveSelection(ConsoleIO io,
                                         FilePlanSelectionStore store,
                                         TrainingPlan plan,
                                         UserProfile profile) {
        try {
            store.save(SelectedPlan.now(plan, profile.getName()));
        } catch (PlanDataException e) {
            io.println();
            io.println("Your plan was selected but could not be saved.");
            io.println("Reason: " + e.getMessage());
            return false;
        }

        io.printHeading("Plan selected");
        io.println(plan.getLabel());
        io.println(plan.toSummary());
        io.println();
        io.println("Saved to: " + store.getFile().toAbsolutePath());
        return true;
    }
}
