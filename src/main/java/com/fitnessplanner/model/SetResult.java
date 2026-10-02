package com.fitnessplanner.model;

import com.fitnessplanner.exception.InvalidInputException;

/** One completed set of a planned exercise. The unit comes from ExerciseResult. */
public final class SetResult {
    private final int setNumber;
    private final int actualAmount;

    public SetResult(int setNumber, int actualAmount) {
        if (setNumber < 1 || actualAmount < 1) {
            throw new InvalidInputException("Set number and actual amount must be positive.");
        }
        this.setNumber = setNumber;
        this.actualAmount = actualAmount;
    }

    public int getSetNumber() { return setNumber; }
    public int getActualAmount() { return actualAmount; }
}
