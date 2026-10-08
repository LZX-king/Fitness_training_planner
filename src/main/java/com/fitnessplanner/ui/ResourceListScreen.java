package com.fitnessplanner.ui;

import com.fitnessplanner.model.UserProfile;
import com.fitnessplanner.model.TrainingPlan;
import com.fitnessplanner.model.enums.TrainingGoal;
import com.fitnessplanner.model.enums.ExperienceLevel;
import com.fitnessplanner.service.TrainingResourceAdvisor;
import com.fitnessplanner.service.TrainingResourceAdvisor.Recommendation;

import java.util.List;

/**
 * 选定计划之后呈现配套的站外训练频道。
 * <p>
 * 只读界面：列出该用户「目标 + 等级」下筛出的频道与推荐理由，不接收输入。
 * 理由与筛选规则都在 TrainingResourceAdvisor 里，这里只负责排版。
 */
public class ResourceListScreen {

    private final ConsoleIO io;
    private final TrainingResourceAdvisor advisor;

    public ResourceListScreen(ConsoleIO io, TrainingResourceAdvisor advisor) {
        this.io = io;
        this.advisor = advisor;
    }

    /** 打印推荐频道；没有合适频道时给出一行说明而不是留白。 */
    public void run(UserProfile profile) {
        show(profile.getGoal(), profile.getExperienceLevel());
    }

    public void run(TrainingPlan plan) {
        show(plan.getGoal(), plan.getLevel());
    }

    private void show(TrainingGoal goal, ExperienceLevel level) {
        List<Recommendation> recommendations = advisor.recommend(goal, level);

        io.printHeading(String.format("Where to train %s online", goal.getLabel()));
        if (recommendations.isEmpty()) {
            io.println("No channels are listed for this goal and level yet.");
            return;
        }

        io.println("Free YouTube channels that match your goal and experience level:");
        for (Recommendation recommendation : recommendations) {
            io.println();
            io.println("  " + recommendation.getResource().getName());
            io.println("      " + recommendation.getResource().getUrl());
            io.println("      " + recommendation.getReason());
        }
        io.println();
    }
}
