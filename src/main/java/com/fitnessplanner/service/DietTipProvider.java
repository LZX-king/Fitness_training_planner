package com.fitnessplanner.service;

import com.fitnessplanner.exception.InvalidInputException;
import com.fitnessplanner.model.enums.TrainingGoal;

import java.util.List;

/**
 * 按训练目标提供预设的饮食提示。
 * <p>
 * 提示是写死在代码里的固定文案，不读 CSV、不保存任何用户数据，也不依赖用户档案：
 * 目标来自已选计划（{@link com.fitnessplanner.model.TrainingPlan#getGoal()}），
 * 因此重启后仍能按存档里的计划显示提示。
 * <p>
 * 措辞只停留在一般性的饮食习惯建议，不写具体热量、营养素克数、减重速度，
 * 也不做疾病或疗效方面的说法；五个目标各有一组固定顺序的文案。
 */
public class DietTipProvider {

    private static final List<String> PHYSICAL_FITNESS_TIPS = List.of(
            "Eat your meals at regular times so your energy stays steady through the week.",
            "Build each day's food around a mix of vegetables, fruit, grains and protein.",
            "Drink water regularly, and a little more on training days.");

    private static final List<String> BUILD_MUSCLE_TIPS = List.of(
            "Include a protein food such as eggs, fish, beans or dairy in your main meals.",
            "Eat enough to support your training; going hungry makes it hard to build and recover.",
            "Have a meal or snack after training to help your muscles recover.");

    private static final List<String> FLEXIBILITY_TIPS = List.of(
            "Keep your meals regular and drink enough water to support daily practice.",
            "A light snack before a stretching session helps you feel comfortable.");

    private static final List<String> LOSE_FAT_TIPS = List.of(
            "Choose balanced meals with plenty of vegetables and protein to stay full for longer.",
            "Watch sugary drinks and snacks between meals; they add up quickly.");

    private static final List<String> ATHLETIC_PERFORMANCE_TIPS = List.of(
            "Plan your meals so training does not start on a full or empty stomach.",
            "After training, eat a normal meal and drink water to replace what you used.");

    /**
     * 某个训练目标对应的饮食提示，顺序即展示顺序。
     *
     * @param goal 训练目标
     * @return 2-3 条固定提示，不可修改，永不为 null
     * @throws InvalidInputException goal 为 null
     */
    public List<String> advise(TrainingGoal goal) {
        if (goal == null) {
            throw new InvalidInputException("A training goal is required to show diet tips.");
        }
        return switch (goal) {
            case PHYSICAL_FITNESS -> PHYSICAL_FITNESS_TIPS;
            case BUILD_MUSCLE -> BUILD_MUSCLE_TIPS;
            case FLEXIBILITY -> FLEXIBILITY_TIPS;
            case LOSE_FAT -> LOSE_FAT_TIPS;
            case ATHLETIC_PERFORMANCE -> ATHLETIC_PERFORMANCE_TIPS;
        };
    }
}
