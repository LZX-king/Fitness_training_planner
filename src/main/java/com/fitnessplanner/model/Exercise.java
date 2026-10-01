package com.fitnessplanner.model;

/**
 * 计划中的一个动作。不可变值对象，数据来自预设计划 CSV。
 * <p>
 * sourceId 记录该动作在开源动作库 rthepen/workout-database 中的原始条目 id，
 * 便于核对与溯源。
 */
public final class Exercise {

    private final String name;
    private final int sets;
    private final int amount;
    private final String unit;
    private final String equipment;
    private final String note;
    private final boolean highImpact;
    private final String sourceId;

    public Exercise(String name,
                    int sets,
                    int amount,
                    String unit,
                    String equipment,
                    String note,
                    boolean highImpact,
                    String sourceId) {
        this.name = name;
        this.sets = sets;
        this.amount = amount;
        this.unit = unit;
        this.equipment = equipment;
        this.note = note;
        this.highImpact = highImpact;
        this.sourceId = sourceId;
    }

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
