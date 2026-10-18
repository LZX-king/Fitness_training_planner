package com.fitnessplanner.ui;

import com.fitnessplanner.exception.InvalidInputException;
import com.fitnessplanner.exception.PlanDataException;
import com.fitnessplanner.model.TrainingPlan;
import com.fitnessplanner.service.DietTipProvider;
import com.fitnessplanner.service.TrainingLogService;

import java.util.List;

/**
 * 饮食提示的 CUI：显示当前已选计划及其训练目标，再按编号列出对应的预设提示。
 * <p>
 * 目标取自存档计划本身，不依赖本次运行填写的资料，因此重启后直接查看即可；
 * 提示文案由 {@link DietTipProvider} 提供，本类只负责显示。
 * 没有可用计划时给出原因后返回，不打印堆栈，也不要求用户重新填写资料。
 */
public class DietTipScreen {

    private final ConsoleIO io;
    private final TrainingLogService service;
    private final DietTipProvider provider;

    public DietTipScreen(ConsoleIO io, TrainingLogService service, DietTipProvider provider) {
        this.io = io;
        this.service = service;
        this.provider = provider;
    }

    /** 显示当前计划的目标与对应提示；未选计划或计划已不存在时只显示原因并返回。 */
    public void showTips() {
        TrainingPlan plan;
        try {
            plan = service.getSelectedPlan();
        } catch (InvalidInputException | PlanDataException e) {
            printError("Could not show the diet tips.", e);
            return;
        }

        io.printHeading("Diet tips");
        io.println("Selected plan: " + plan.getId() + " " + plan.getName());
        io.println("Training goal: " + plan.getGoal().getLabel());
        io.println("These are general diet tips, not personalised nutrition or medical advice.");
        io.println();

        List<String> tips = provider.advise(plan.getGoal());
        for (int i = 0; i < tips.size(); i++) {
            io.println("  " + (i + 1) + ". " + tips.get(i));
        }
    }

    /** 与项目其余界面一致：一句说明加一行原因，不打印堆栈。 */
    private void printError(String headline, RuntimeException e) {
        io.println();
        io.println(headline);
        io.println("Reason: " + e.getMessage());
    }
}
