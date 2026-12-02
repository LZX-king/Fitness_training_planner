package com.fitnessplanner.service;

import com.fitnessplanner.model.TrainingSession;

import java.time.LocalDate;
import java.util.List;

/** Objective 30-day activity summary across all plans, based only on saved sessions. */
public record RecentTrainingSummary(int trainingDays, int sessions, int planCount,
                                    int previousTrainingDays) {
    public static RecentTrainingSummary from(List<TrainingSession> history, LocalDate today) {
        LocalDate currentStart = today.minusDays(29);
        LocalDate previousStart = currentStart.minusDays(30);
        var current = history.stream().filter(session ->
                !session.getDate().isBefore(currentStart) && !session.getDate().isAfter(today)).toList();
        long previousDays = history.stream().filter(session ->
                !session.getDate().isBefore(previousStart) && session.getDate().isBefore(currentStart))
                .map(TrainingSession::getDate).distinct().count();
        return new RecentTrainingSummary((int) current.stream().map(TrainingSession::getDate).distinct().count(),
                current.size(), (int) current.stream().map(TrainingSession::getPlanId).distinct().count(),
                (int) previousDays);
    }

    public String description() {
        if (sessions == 0) return "No sessions in the last 30 days. Record a session to start tracking.";
        int change = trainingDays - previousTrainingDays;
        String comparison = change > 0 ? change + " more training days than the previous 30 days."
                : change < 0 ? -change + " fewer training days than the previous 30 days."
                : "The same number of training days as the previous 30 days.";
        return "Last 30 days: " + trainingDays + " training days, " + sessions
                + " sessions, " + planCount + " plans. " + comparison;
    }
}
