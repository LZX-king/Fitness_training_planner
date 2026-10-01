package com.fitnessplanner.model.enums;

/**
 * BMI 档位。由身高体重算出，用于给推荐计划附上一句适配提示。
 * <p>
 * 不实现 MenuOption：它不是让用户挑选的选项，而是根据档案推导出来的状态。
 */
public enum BmiCategory {

    UNDERWEIGHT("Underweight", 0.0, 18.5,
            "Your BMI is below the healthy range. A weight-gain goal is usually a better fit than fat loss."),
    NORMAL("Normal weight", 18.5, 25.0,
            "Your BMI is in the healthy range. Keep training consistent and progress gradually."),
    OVERWEIGHT("Overweight", 25.0, 30.0,
            "Your BMI is above the healthy range. Steady cardio plus full-body strength work is a good mix."),
    OBESE("Obese", 30.0, Double.MAX_VALUE,
            "Your BMI is well above the healthy range. Start with low-impact work and build up gradually.");

    private final String label;
    private final double lowerBound;
    private final double upperBound;
    private final String guidance;

    BmiCategory(String label, double lowerBound, double upperBound, String guidance) {
        this.label = label;
        this.lowerBound = lowerBound;
        this.upperBound = upperBound;
        this.guidance = guidance;
    }

    public String getLabel() { return label; }

    /** 下界，含。 */
    public double getLowerBound() { return lowerBound; }

    /** 上界，不含。 */
    public double getUpperBound() { return upperBound; }

    public String getGuidance() { return guidance; }

    /** 按 BMI 数值归入档位。 */
    public static BmiCategory forBmi(double bmi) {
        for (BmiCategory category : values()) {
            if (bmi >= category.lowerBound && bmi < category.upperBound) {
                return category;
            }
        }
        // 数值异常（NaN 或负数）时按最保守的档位处理，不让调用方拿到 null
        return OBESE;
    }

    @Override
    public String toString() { return label; }
}
