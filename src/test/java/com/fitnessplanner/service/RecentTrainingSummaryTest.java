package com.fitnessplanner.service;

import com.fitnessplanner.model.ExerciseResult;
import com.fitnessplanner.model.SetResult;
import com.fitnessplanner.model.TrainingSession;
import org.junit.Test;

import java.time.LocalDate;
import java.util.List;

import static org.junit.Assert.assertEquals;

public class RecentTrainingSummaryTest {
    private static TrainingSession session(String id, LocalDate date, String plan) {
        return new TrainingSession(id, date, plan, 1,
                List.of(new ExerciseResult(plan + "-E1", "Squat", "reps",
                        List.of(new SetResult(1, 10)))));
    }

    @Test
    public void countsDistinctDaysAndAllPlansWithinRollingThirtyDays() {
        LocalDate today = LocalDate.of(2026, 12, 2);
        var summary = RecentTrainingSummary.from(List.of(
                session("1", today, "A"), session("2", today, "B"),
                session("3", today.minusDays(29), "A"),
                session("4", today.minusDays(30), "B"),
                session("5", today.minusDays(59), "B"),
                session("6", today.minusDays(60), "A"),
                session("7", today.plusDays(1), "A")), today);
        assertEquals(2, summary.trainingDays());
        assertEquals(3, summary.sessions());
        assertEquals(2, summary.planCount());
        assertEquals(2, summary.previousTrainingDays());
    }
}
