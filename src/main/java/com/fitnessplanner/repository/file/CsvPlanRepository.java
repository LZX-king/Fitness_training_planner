package com.fitnessplanner.repository.file;

import com.fitnessplanner.exception.PlanDataException;
import com.fitnessplanner.model.Exercise;
import com.fitnessplanner.model.PlanDay;
import com.fitnessplanner.model.TrainingPlan;
import com.fitnessplanner.model.enums.ExperienceLevel;
import com.fitnessplanner.model.enums.TrainingGoal;
import com.fitnessplanner.repository.PlanRepository;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

/**
 * 从随包 CSV 读取预设计划的具体实现。
 * <p>
 * 两份数据文件：data/plans.csv 是计划级信息，data/plan_exercises.csv 是动作明细。
 * 后者的行按「计划 → 训练日 → 动作顺序」排列，这里按这个顺序聚合，不再额外排序。
 * <p>
 * 计划数据量很小（45 份计划 / 920 条动作），构造时一次读入并常驻内存，
 * 避免每次匹配都碰磁盘。
 */
public class CsvPlanRepository extends AbstractCsvRepository implements PlanRepository {

    private static final String PLANS_RESOURCE = "data/plans.csv";
    private static final String EXERCISES_RESOURCE = "data/plan_exercises.csv";

    private final List<TrainingPlan> plans;

    public CsvPlanRepository() {
        Map<String, List<PlanDay>> daysByPlan = loadDays();
        this.plans = loadPlans(daysByPlan);
    }

    @Override
    public List<TrainingPlan> findAll() {
        return plans;
    }

    @Override
    public Optional<TrainingPlan> findById(String planId) {
        if (planId == null) {
            return Optional.empty();
        }
        for (TrainingPlan plan : plans) {
            if (plan.getId().equalsIgnoreCase(planId.trim())) {
                return Optional.of(plan);
            }
        }
        return Optional.empty();
    }

    /** 读动作明细，聚合成「计划 ID -> 训练日列表」。 */
    private Map<String, List<PlanDay>> loadDays() {
        CsvTable table = readTable(EXERCISES_RESOURCE);

        Map<String, Map<Integer, List<Exercise>>> exercisesByDay = new LinkedHashMap<>();
        Map<String, Map<Integer, String>> themeByDay = new LinkedHashMap<>();
        Set<String> exerciseIds = new HashSet<>();

        for (String[] row : table.rows()) {
            String planId = table.field(row, "plan_id");
            int dayNumber = table.intField(row, "day");

            // exercise_id 是记录动作的稳定依据：必须非空且在整个预设数据中唯一，
            // 否则训练记录会指向不确定的动作
            String exerciseId = table.field(row, "exercise_id").trim();
            if (exerciseId.isEmpty()) {
                throw new PlanDataException("Missing exercise_id for plan " + planId
                        + " day " + dayNumber + " in " + EXERCISES_RESOURCE + ".");
            }
            if (!exerciseIds.add(exerciseId)) {
                throw new PlanDataException("Duplicate exercise_id in " + EXERCISES_RESOURCE
                        + ": " + exerciseId + ".");
            }

            Exercise exercise = new Exercise(
                    exerciseId,
                    table.field(row, "exercise_name"),
                    table.intField(row, "sets"),
                    table.intField(row, "amount"),
                    table.field(row, "unit"),
                    table.field(row, "equipment"),
                    table.field(row, "note"),
                    table.booleanField(row, "high_impact"),
                    table.field(row, "source_id"));

            exercisesByDay
                    .computeIfAbsent(planId, key -> new LinkedHashMap<>())
                    .computeIfAbsent(dayNumber, key -> new ArrayList<>())
                    .add(exercise);

            themeByDay
                    .computeIfAbsent(planId, key -> new LinkedHashMap<>())
                    .putIfAbsent(dayNumber, table.field(row, "day_theme"));
        }

        Map<String, List<PlanDay>> daysByPlan = new LinkedHashMap<>();
        for (Map.Entry<String, Map<Integer, List<Exercise>>> entry : exercisesByDay.entrySet()) {
            String planId = entry.getKey();
            List<PlanDay> days = new ArrayList<>();
            for (Map.Entry<Integer, List<Exercise>> day : entry.getValue().entrySet()) {
                days.add(new PlanDay(
                        day.getKey(),
                        themeByDay.get(planId).get(day.getKey()),
                        day.getValue()));
            }
            daysByPlan.put(planId, days);
        }
        return daysByPlan;
    }

    /** 读计划级信息，并接上各自的训练日。 */
    private List<TrainingPlan> loadPlans(Map<String, List<PlanDay>> daysByPlan) {
        CsvTable table = readTable(PLANS_RESOURCE);

        List<TrainingPlan> loaded = new ArrayList<>();
        for (String[] row : table.rows()) {
            String planId = table.field(row, "plan_id");
            List<PlanDay> days = daysByPlan.get(planId);
            if (days == null || days.isEmpty()) {
                throw new PlanDataException(
                        "Plan " + planId + " has no exercises in " + EXERCISES_RESOURCE + ".");
            }

            loaded.add(new TrainingPlan(
                    planId,
                    table.field(row, "name"),
                    parseLevel(table.field(row, "level_code")),
                    parseGoal(table.field(row, "goal_code")),
                    table.intField(row, "days_per_week"),
                    table.intField(row, "minutes"),
                    table.field(row, "setting"),
                    table.field(row, "equipment"),
                    table.field(row, "summary"),
                    days));
        }

        if (loaded.isEmpty()) {
            throw new PlanDataException("No plans could be loaded from " + PLANS_RESOURCE + ".");
        }
        return loaded;
    }

    /**
     * 按 code 解析等级。数据文件里同时存了人类可读的名称，但这里只认 code，
     * 这样主模板和枚举的文案差异不会影响读取。
     */
    private static ExperienceLevel parseLevel(String code) {
        try {
            return ExperienceLevel.fromCode(code);
        } catch (IllegalArgumentException e) {
            throw new PlanDataException("Unknown experience level code in plan data: " + code, e);
        }
    }

    private static TrainingGoal parseGoal(String code) {
        try {
            return TrainingGoal.fromCode(code);
        } catch (IllegalArgumentException e) {
            throw new PlanDataException("Unknown training goal code in plan data: " + code, e);
        }
    }
}
