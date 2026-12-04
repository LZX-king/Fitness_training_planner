package com.fitnessplanner.service;

import com.fitnessplanner.model.TrainingResource;
import com.fitnessplanner.model.UserProfile;
import com.fitnessplanner.model.enums.ExperienceLevel;
import com.fitnessplanner.model.enums.TrainingGoal;

import java.util.ArrayList;
import java.util.Collections;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.List;
import java.util.Map;

/**
 * 按「训练目标 + 经验等级」推荐站外的 YouTube 训练频道。
 * <p>
 * 频道清单与推荐规则以常量形式放在这里：这些是固定的编辑内容而不是用户数据，
 * 规模也小（10 个频道、5 个目标），单独做一套 CSV 仓库只会增加读取与校验的负担。
 * <p>
 * 筛选分两步，与 PlanMatcher 的思路一致：
 * <ol>
 *   <li><b>主条件</b>——训练目标决定候选频道；</li>
 *   <li><b>过滤</b>——去掉不面向该等级频道的频道，同时保留清单里的原始顺序。</li>
 * </ol>
 * 每个目标都至少有一个面向全等级的频道，所以不会筛空。
 */
public class TrainingResourceAdvisor {

    private static final TrainingResource FITNESS_BLENDER = new TrainingResource(
            "Fitness Blender",
            "https://www.youtube.com/user/FitnessBlender",
            EnumSet.allOf(ExperienceLevel.class));

    private static final TrainingResource JEFF_NIPPARD = new TrainingResource(
            "Jeff Nippard",
            "https://www.youtube.com/@JeffNippard",
            EnumSet.of(ExperienceLevel.INTERMEDIATE, ExperienceLevel.ADVANCED));

    private static final TrainingResource YOGA_WITH_ADRIENE = new TrainingResource(
            "Yoga With Adriene",
            "https://www.youtube.com/user/yogawithadriene",
            EnumSet.allOf(ExperienceLevel.class));

    private static final TrainingResource THE_BIONEER = new TrainingResource(
            "The Bioneer",
            "https://www.youtube.com/@TheBioneer",
            EnumSet.of(ExperienceLevel.INTERMEDIATE, ExperienceLevel.ADVANCED));

    private static final TrainingResource HYBRID_CALISTHENICS = new TrainingResource(
            "Hybrid Calisthenics",
            "https://www.youtube.com/@hybridcalisthenics",
            EnumSet.of(ExperienceLevel.BEGINNER, ExperienceLevel.INTERMEDIATE));

    private static final TrainingResource TOM_MERRICK = new TrainingResource(
            "Tom Merrick (Bodyweight Warrior)",
            "https://www.youtube.com/@BodyweightWarrior",
            EnumSet.allOf(ExperienceLevel.class));

    private static final TrainingResource ATHLEAN_X = new TrainingResource(
            "ATHLEAN-X",
            "https://www.youtube.com/@athleanx",
            EnumSet.of(ExperienceLevel.INTERMEDIATE, ExperienceLevel.ADVANCED));

    private static final TrainingResource ZOEY = new TrainingResource(
            "周六野 Zoey",
            "https://www.youtube.com/channel/UC-PTZe2Nx-Pozlmi1o3vSyQ",
            EnumSet.of(ExperienceLevel.BEGINNER, ExperienceLevel.INTERMEDIATE));

    private static final TrainingResource MAY_FIT = new TrainingResource(
            "May Fit",
            "https://www.youtube.com/channel/UCxGeKqFaKqpzkuFNGCFjcuA",
            EnumSet.of(ExperienceLevel.BEGINNER, ExperienceLevel.INTERMEDIATE));

    private static final TrainingResource GYM_BEGINNER = new TrainingResource(
            "GymBeginner 健身入門",
            "https://www.youtube.com/@GymbeginnerVideoChannel",
            EnumSet.of(ExperienceLevel.BEGINNER));

    /** 目标 -> 候选频道。用 EnumMap 保证遍历顺序与枚举声明一致，结果可复现。 */
    private static final Map<TrainingGoal, List<Recommendation>> BY_GOAL = buildByGoal();

    /**
     * 找出该用户目标下、且面向其经验等级的频道。
     *
     * @return 推荐频道，顺序与清单一致；该组合没有合适频道时返回空列表
     */
    public List<Recommendation> recommend(UserProfile profile) {
        return recommend(profile.getGoal(), profile.getExperienceLevel());
    }

    public List<Recommendation> recommend(TrainingGoal goal, ExperienceLevel level) {
        List<Recommendation> hits = new ArrayList<>();

        for (Recommendation candidate : BY_GOAL.get(goal)) {
            if (candidate.getResource().supports(level)) {
                hits.add(candidate);
            }
        }
        return hits;
    }

    /**
     * 频道清单。推荐理由写得短而具体，指向频道实际讲什么，
     * 这样用户看完就知道该频道和自己的目标是什么关系。
     */
    private static Map<TrainingGoal, List<Recommendation>> buildByGoal() {
        Map<TrainingGoal, List<Recommendation>> map = new EnumMap<>(TrainingGoal.class);

        map.put(TrainingGoal.PHYSICAL_FITNESS, List.of(
                new Recommendation(FITNESS_BLENDER,
                        "Follow-along cardio, HIIT and circuit sessions that build everyday stamina without a gym."),
                new Recommendation(HYBRID_CALISTHENICS,
                        "Bodyweight progressions at every difficulty, good for building general fitness anywhere."),
                new Recommendation(MAY_FIT,
                        "Chinese-language home strength and cardio sessions with clear follow-along structure."),
                new Recommendation(GYM_BEGINNER,
                        "Cantonese beginner-friendly movement demonstrations, including gentle home exercise.")));

        map.put(TrainingGoal.BUILD_MUSCLE, List.of(
                new Recommendation(JEFF_NIPPARD,
                        "Evidence-based hypertrophy coaching on training volume, progression and exercise selection."),
                new Recommendation(FITNESS_BLENDER,
                        "Extra strength and hypertrophy sessions to add volume alongside your main plan."),
                new Recommendation(MAY_FIT,
                        "Chinese-language dumbbell and gym strength sessions for learning a repeatable routine.")));

        map.put(TrainingGoal.FLEXIBILITY, List.of(
                new Recommendation(YOGA_WITH_ADRIENE,
                        "Guided yoga flows for flexibility, mobility and post-training recovery."),
                new Recommendation(TOM_MERRICK,
                        "Focused hip, shoulder and full-body mobility routines that build usable range of motion."),
                new Recommendation(MAY_FIT,
                        "Chinese-language stretching and cool-down videos to follow after a workout.")));

        map.put(TrainingGoal.LOSE_FAT, List.of(
                new Recommendation(FITNESS_BLENDER,
                        "Follow-along cardio and HIIT sessions for adding regular activity to a fat-loss goal."),
                new Recommendation(ZOEY,
                        "Chinese-language low-equipment cardio and home workouts that are easy to follow."),
                new Recommendation(MAY_FIT,
                        "Chinese-language home cardio and strength sessions with beginner options.")));

        map.put(TrainingGoal.ATHLETIC_PERFORMANCE, List.of(
                new Recommendation(THE_BIONEER,
                        "Functional training for strength, speed, body control and athletic movement."),
                new Recommendation(ATHLEAN_X,
                        "Strength and performance training with a strong focus on technique and joint-safe execution."),
                new Recommendation(HYBRID_CALISTHENICS,
                        "Beginner bodyweight progressions for a basic strength and body-control foundation.")));

        return Collections.unmodifiableMap(map);
    }

    /**
     * 一条推荐：频道本身，加上它对本训练目标的推荐理由。
     * 理由跟着目标走而不是跟着频道走，所以放在这里而不是 TrainingResource 上。
     */
    public static final class Recommendation {

        private final TrainingResource resource;
        private final String reason;

        Recommendation(TrainingResource resource, String reason) {
            this.resource = resource;
            this.reason = reason;
        }

        public TrainingResource getResource() { return resource; }

        public String getReason() { return reason; }

        @Override
        public String toString() {
            return resource.getName() + " - " + reason;
        }
    }
}
