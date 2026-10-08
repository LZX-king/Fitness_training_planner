package com.fitnessplanner.model;

/**
 * 计划中的一个动作。不可变值对象，数据来自预设计划 CSV。
 * <p>
 * exerciseId 是计划内的稳定动作 ID（CSV 的 exercise_id 列，例如 PF01-D1-E1），
 * 训练记录用它标识动作；ID 显式写在数据里，不随 CSV 行顺序或展示顺序变化。
 * <p>
 * sourceId 记录该动作在开源动作库 rthepen/workout-database 中的原始条目 id，
 * 便于核对与溯源；它是外部来源 ID，不能当作计划内动作 ID 使用。
 */
public final class Exercise {

    private final String exerciseId;
    private final String name;
    private final int sets;
    private final int amount;
    private final String unit;
    private final String equipment;
    private final String note;
    private final boolean highImpact;
    private final String sourceId;

    public Exercise(String exerciseId,
                    String name,
                    int sets,
                    int amount,
                    String unit,
                    String equipment,
                    String note,
                    boolean highImpact,
                    String sourceId) {
        this.exerciseId = exerciseId;
        this.name = name;
        this.sets = sets;
        this.amount = amount;
        this.unit = unit;
        this.equipment = equipment;
        this.note = note;
        this.highImpact = highImpact;
        this.sourceId = sourceId;
    }

    /** 计划内稳定动作 ID，例如 PF01-D1-E1。 */
    public String getExerciseId() { return exerciseId; }

    public String getName() { return name; }
    public int getSets() { return sets; }
    public int getAmount() { return amount; }
    public String getUnit() { return unit; }
    public String getEquipment() { return equipment; }
    public String getNote() { return note; }

    /** 是否属于跳跃/冲刺这类高冲击动作，供 BMI 提示使用。 */
    public boolean isHighImpact() { return highImpact; }

    public String getSourceId() { return sourceId; }

    /** 一行剂量描述，例如 "3 x 12 reps"。 */
    public String getDosage() {
        return sets + " x " + amount + " " + unit;
    }

    @Override
    public String toString() {
        return name + " (" + getDosage() + ")";
    }
}
