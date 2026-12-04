package com.fitnessplanner.model;

import com.fitnessplanner.exception.InvalidInputException;

import java.util.List;

/** Actual sets for one exercise entry in a selected plan day. */
public final class ExerciseResult {
    private final String exerciseId;
    private final String exerciseName;
    private final String unit;
    private final List<SetResult> sets;
    private final ExerciseFeeling feeling;

    public ExerciseResult(String exerciseId, String exerciseName, String unit, List<SetResult> sets) {
        this(exerciseId, exerciseName, unit, sets, null);
    }

    public ExerciseResult(String exerciseId, String exerciseName, String unit, List<SetResult> sets,
                          ExerciseFeeling feeling) {
        if (exerciseId == null || exerciseId.isBlank()
                || exerciseName == null || exerciseName.isBlank()
                || unit == null || unit.isBlank()
                || sets == null || sets.isEmpty()) {
            throw new InvalidInputException("Exercise result needs an ID, name, unit and completed sets.");
        }
        for (int i = 0; i < sets.size(); i++) {
            if (sets.get(i) == null || sets.get(i).getSetNumber() != i + 1) {
                throw new InvalidInputException("Completed sets must be numbered from 1 without gaps.");
            }
        }
        this.exerciseId = exerciseId.trim();
        this.exerciseName = exerciseName.trim();
        this.unit = unit.trim();
        this.sets = List.copyOf(sets);
        this.feeling = feeling;
    }

    public String getExerciseId() { return exerciseId; }
    public String getExerciseName() { return exerciseName; }
    public String getUnit() { return unit; }
    public List<SetResult> getSets() { return sets; }
    public ExerciseFeeling getFeeling() { return feeling; }
}
