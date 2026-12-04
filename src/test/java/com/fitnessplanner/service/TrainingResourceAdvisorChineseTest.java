package com.fitnessplanner.service;

import com.fitnessplanner.model.enums.ExperienceLevel;
import com.fitnessplanner.model.enums.TrainingGoal;
import org.junit.Test;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

public class TrainingResourceAdvisorChineseTest {
    @Test
    public void chineseChannelsAreRelevantAndEveryGoalLevelStillHasRecommendations() {
        var advisor = new TrainingResourceAdvisor();
        var fatLoss = advisor.recommend(TrainingGoal.LOSE_FAT, ExperienceLevel.BEGINNER);
        assertTrue(fatLoss.stream().anyMatch(item -> item.getResource().getName().contains("周六野")));
        assertTrue(fatLoss.stream().anyMatch(item -> item.getResource().getName().equals("May Fit")));
        assertFalse(advisor.recommend(TrainingGoal.LOSE_FAT, ExperienceLevel.ADVANCED)
                .stream().anyMatch(item -> item.getResource().getName().contains("周六野")));
        for (TrainingGoal goal : TrainingGoal.values()) {
            for (ExperienceLevel level : ExperienceLevel.values()) {
                assertFalse(goal + " / " + level, advisor.recommend(goal, level).isEmpty());
            }
        }
    }
}
