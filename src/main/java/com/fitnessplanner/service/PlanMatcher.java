package com.fitnessplanner.service;

import com.fitnessplanner.model.TrainingPlan;
import com.fitnessplanner.model.UserProfile;
import com.fitnessplanner.repository.PlanRepository;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * FR-1.2 的计划匹配。
 * <p>
 * 匹配分两步：
 * <ol>
 *   <li><b>主条件</b>——训练目标与经验等级必须完全一致，这一步决定候选集；</li>
 *   <li><b>排序</b>——在候选集里按单次时长与每周天数的接近程度打分，降序排列。</li>
 * </ol>
 * 年龄与身高体重不参与筛选，也不进分数；它们由 BodyMetricsAdvisor 转成提示，
 * 附在推荐项上。这样每个「目标 + 等级」组合都保证能列出候选，不会筛空。
 */
public class PlanMatcher {

    /** 单次时长完全命中时的加分。 */
    private static final int DURATION_EXACT_BONUS = 100;
    /** 时长每差一分钟扣的分。 */
    private static final int DURATION_PENALTY_PER_MINUTE = 2;

    /** 每周天数完全命中时的加分。 */
    private static final int DAYS_EXACT_BONUS = 50;
    /** 每周天数每差一天扣的分。 */
    private static final int DAYS_PENALTY_PER_DAY = 10;

    private final PlanRepository repository;

    public PlanMatcher(PlanRepository repository) {
        this.repository = repository;
    }

    /**
     * 找出该用户的目标与等级下的全部计划，按匹配度降序排列。
     * 分数相同时按计划 ID 排序，保证每次运行结果一致。
     *
     * @return 匹配到的计划；正常情况下每个组合有 3 份，找不到时返回空列表
     */
    public List<PlanMatch> match(UserProfile profile) {
        List<PlanMatch> matches = new ArrayList<>();

        for (TrainingPlan plan : repository.findAll()) {
            if (plan.getGoal() != profile.getGoal()
                    || plan.getLevel() != profile.getExperienceLevel()) {
                continue;
            }
            matches.add(new PlanMatch(plan, score(plan, profile)));
        }

        matches.sort(Comparator
                .comparingInt(PlanMatch::getScore).reversed()
                .thenComparing(match -> match.getPlan().getId()));

        return matches;
    }

    /**
     * 匹配度打分：时长与天数越贴近用户所填，分数越高。
     * 时长权重高于天数（100 对 50），因为用户对单次能练多久的感知更明确。
     */
    private int score(TrainingPlan plan, UserProfile profile) {
        int durationDifference = Math.abs(plan.getMinutes() - profile.getSessionDuration().getMinutes());
        int durationScore = durationDifference == 0
                ? DURATION_EXACT_BONUS
                : -durationDifference * DURATION_PENALTY_PER_MINUTE;

        int daysDifference = Math.abs(plan.getDaysPerWeek() - profile.getDaysPerWeek());
        int daysScore = daysDifference == 0
                ? DAYS_EXACT_BONUS
                : -daysDifference * DAYS_PENALTY_PER_DAY;

        return durationScore + daysScore;
    }

    /**
     * 一条匹配结果：计划本身，加上它的匹配度和名次。
     * 名次放在这里，UI 就不用自己判断谁是推荐项。
     */
    public static final class PlanMatch {

        private final TrainingPlan plan;
        private final int score;

        PlanMatch(TrainingPlan plan, int score) {
            this.plan = plan;
            this.score = score;
        }

        public TrainingPlan getPlan() { return plan; }

        /** 匹配度分数，仅供比较与调试，不直接展示给用户。 */
        public int getScore() { return score; }

        @Override
        public String toString() {
            return plan.getLabel() + " (score " + score + ")";
        }
    }
}
