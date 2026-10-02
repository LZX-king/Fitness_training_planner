package com.fitnessplanner.model;

import com.fitnessplanner.exception.InvalidInputException;

import java.time.LocalDate;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

/** One completed plan day on one date; keeps a snapshot of recorded exercises. */
public final class TrainingSession {
    private final String sessionId;
    private final LocalDate date;
    private final String planId;
    private final int dayNumber;
    private final List<ExerciseResult> results;

    public TrainingSession(String sessionId, LocalDate date, String planId,
                           int dayNumber, List<ExerciseResult> results) {
        if (sessionId == null || sessionId.isBlank() || date == null
                || planId == null || planId.isBlank() || dayNumber < 1
                || results == null || results.isEmpty()) {
            throw new InvalidInputException("Training session needs an ID, date, plan day and results.");
        }
        Set<String> exerciseIds = new HashSet<>();
        for (ExerciseResult result : results) {
            if (result == null || !exerciseIds.add(result.getExerciseId())) {
                throw new InvalidInputException("Training session has a missing or duplicate exercise.");
            }
        }
        this.sessionId = sessionId.trim();
        this.date = date;
        this.planId = planId.trim();
        this.dayNumber = dayNumber;
        this.results = List.copyOf(results);
    }

    public static TrainingSession create(LocalDate date, String planId,
                                         int dayNumber, List<ExerciseResult> results) {
        return new TrainingSession(UUID.randomUUID().toString(), date, planId, dayNumber, results);
    }

    public String getSessionId() { return sessionId; }
    public LocalDate getDate() { return date; }
    public String getPlanId() { return planId; }
    public int getDayNumber() { return dayNumber; }
    public List<ExerciseResult> getResults() { return results; }
}
