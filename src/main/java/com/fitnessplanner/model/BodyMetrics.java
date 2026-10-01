package com.fitnessplanner.model;

import com.fitnessplanner.exception.InvalidInputException;
import com.fitnessplanner.model.enums.BmiCategory;

/**
 * 由身高体重推导出的身体指标。目前只有 BMI，
 * 后续若要加基础代谢率一类的指标也放在这里，不往 UserProfile 里堆。
 */
public final class BodyMetrics {

    private static final double CM_PER_METRE = 100.0;

    private final int heightCm;
    private final double weightKg;

    public BodyMetrics(int heightCm, double weightKg) {
        if (heightCm <= 0) {
            throw new InvalidInputException("Height must be positive, but was " + heightCm + ".");
        }
        if (weightKg <= 0) {
            throw new InvalidInputException("Weight must be positive, but was " + weightKg + ".");
        }
        this.heightCm = heightCm;
        this.weightKg = weightKg;
    }

    public int getHeightCm() { return heightCm; }
    public double getWeightKg() { return weightKg; }

    /** BMI = 体重(kg) / 身高(m)^2。 */
    public double getBmi() {
        double heightM = heightCm / CM_PER_METRE;
        return weightKg / (heightM * heightM);
    }

    public BmiCategory getCategory() {
        return BmiCategory.forBmi(getBmi());
    }

    /** 形如 "BMI 24.2 (Normal weight)"。 */
    public String toSummary() {
        return String.format("BMI %.1f (%s)", getBmi(), getCategory().getLabel());
    }

    @Override
    public String toString() {
        return toSummary();
    }
}
