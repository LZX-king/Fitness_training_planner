package com.fitnessplanner.service;

import com.fitnessplanner.model.BodyMetrics;
import com.fitnessplanner.model.TrainingPlan;
import com.fitnessplanner.model.UserProfile;
import com.fitnessplanner.model.enums.BmiCategory;
import com.fitnessplanner.model.enums.TrainingGoal;

import java.util.ArrayList;
import java.util.List;

/**
 * 把年龄与身高体重转成给用户看的提示。
 * <p>
 * 这些提示只影响用户看到什么说明，不影响候选集，也不参与匹配度打分——
 * 目标是/等级才是主条件，身体数据的作用是「提醒」而不是「拦人」。
 * <p>
 * 措辞刻意停留在一般性的运动建议，不做医疗判断；遇到需要专业意见的情况，
 * 引导用户去咨询专业人士。
 */
public class BodyMetricsAdvisor {

    private static final int OLDER_TRAINEE_AGE = 60;
    private static final int YOUNGER_TRAINEE_AGE = 17;

    /**
     * 生成提示列表，顺序即展示顺序。
     *
     * @param profile     用户档案
     * @param recommended 匹配度最高、被标为推荐的那份计划
     * @param candidates  同一目标与等级下的全部候选，用于指出更温和的替代方案
     * @return 提示文本；没有特别要说的就只返回 BMI 一行
     */
    public List<String> advise(UserProfile profile, TrainingPlan recommended, List<TrainingPlan> candidates) {
        List<String> notes = new ArrayList<>();
        BodyMetrics metrics = profile.getBodyMetrics();
        BmiCategory category = metrics.getCategory();

        notes.add(metrics.toSummary() + " - " + category.getGuidance());

        addImpactNote(notes, category, recommended, candidates);
        addGoalSuitabilityNote(notes, category, profile.getGoal());
        addAgeNote(notes, profile.getAge());

        return notes;
    }

    /** BMI 偏高却选了含跳跃/冲刺的计划时，指出同目标下更温和的那一份。 */
    private void addImpactNote(List<String> notes,
                               BmiCategory category,
                               TrainingPlan recommended,
                               List<TrainingPlan> candidates) {
        if (category != BmiCategory.OVERWEIGHT && category != BmiCategory.OBESE) {
            return;
        }
        if (!recommended.hasHighImpactWork()) {
            return;
        }

        TrainingPlan gentler = findLowerImpactAlternative(recommended, candidates);
        if (gentler != null) {
            notes.add(String.format(
                    "Heads up: %s includes jumping or sprinting work, which is harder on the joints at a "
                            + "higher body weight. %s (%d minutes) covers the same goal with lower impact.",
                    recommended.getName(), gentler.getName(), gentler.getMinutes()));
        } else {
            notes.add(String.format(
                    "Heads up: %s includes jumping or sprinting work, which is harder on the joints at a "
                            + "higher body weight. Consider swapping those for the step-back variations "
                            + "listed in the notes.",
                    recommended.getName()));
        }
    }

    /** 体重偏轻却选择减脂目标时给出提醒。 */
    private void addGoalSuitabilityNote(List<String> notes, BmiCategory category, TrainingGoal goal) {
        if (category == BmiCategory.UNDERWEIGHT && goal == TrainingGoal.LOSE_FAT) {
            notes.add("Your BMI is below the healthy range but your goal is fat loss. "
                    + "Building muscle is usually the better target at this point. "
                    + "Worth checking with a doctor or dietitian before starting a calorie deficit.");
        }
    }

    /** 年龄两端的训练提示。 */
    private void addAgeNote(List<String> notes, int age) {
        if (age >= OLDER_TRAINEE_AGE) {
            notes.add(String.format(
                    "At %d, spend longer on the warm-up and leave more recovery time between sessions. "
                            + "Progress the load more slowly than the plan suggests if anything feels off.",
                    age));
        } else if (age <= YOUNGER_TRAINEE_AGE) {
            notes.add(String.format(
                    "At %d, technique matters more than load. Keep the rep ranges as written and "
                            + "avoid adding weight until every rep looks the same.",
                    age));
        }
    }

    /** 在候选里找一份不含高冲击动作的计划，优先选时长最接近的。 */
    private static TrainingPlan findLowerImpactAlternative(TrainingPlan recommended,
                                                           List<TrainingPlan> candidates) {
        TrainingPlan best = null;
        int bestDistance = Integer.MAX_VALUE;

        for (TrainingPlan candidate : candidates) {
            if (candidate.getId().equals(recommended.getId()) || candidate.hasHighImpactWork()) {
                continue;
            }
            int distance = Math.abs(candidate.getMinutes() - recommended.getMinutes());
            if (distance < bestDistance) {
                best = candidate;
                bestDistance = distance;
            }
        }
        return best;
    }
}
