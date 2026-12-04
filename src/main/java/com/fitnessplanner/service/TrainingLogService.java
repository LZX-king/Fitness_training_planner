package com.fitnessplanner.service;

import com.fitnessplanner.exception.InvalidInputException;
import com.fitnessplanner.exception.PlanDataException;
import com.fitnessplanner.model.Exercise;
import com.fitnessplanner.model.ExerciseResult;
import com.fitnessplanner.model.ExerciseFeeling;
import com.fitnessplanner.model.PlanDay;
import com.fitnessplanner.model.SelectedPlan;
import com.fitnessplanner.model.SetResult;
import com.fitnessplanner.model.TrainingPlan;
import com.fitnessplanner.model.TrainingSession;
import com.fitnessplanner.repository.PlanRepository;
import com.fitnessplanner.repository.PlanSelectionStore;
import com.fitnessplanner.repository.TrainingSessionStore;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * 训练记录的业务层：读取当前已选计划，把用户录入的实际完成情况存成训练记录，
 * 并提供历史与更正。
 * <p>
 * 三个依赖都通过接口传入，服务不自己 new 文件实现，方便后续换成 Project 2 的 Derby。
 * <p>
 * 记录里保存动作名称与原计划单位的快照：计划数据以后改动，历史记录仍能读懂。
 * 实际组数与每组数量都由用户录入，不要求与计划的 sets/amount 一致。
 * <p>
 * 动作 ID 直接来自预设数据的 exercise_id（{@link Exercise#getExerciseId()}），
 * 与动作在计划中的位置无关，CSV 行顺序调整也不会改变已保存记录的含义。
 */
public class TrainingLogService {

    private final PlanRepository planRepository;
    private final PlanSelectionStore selectionStore;
    private final TrainingSessionStore sessionStore;

    public TrainingLogService(PlanRepository planRepository,
                              PlanSelectionStore selectionStore,
                              TrainingSessionStore sessionStore) {
        this.planRepository = planRepository;
        this.selectionStore = selectionStore;
        this.sessionStore = sessionStore;
    }

    /**
     * 当前选定的完整计划。
     *
     * @throws InvalidInputException 用户还没选过计划
     * @throws PlanDataException     存档里的计划 ID 在当前计划数据中已不存在
     */
    public TrainingPlan getSelectedPlan() {
        SelectedPlan selection = selectionStore.load()
                .orElseThrow(() -> new InvalidInputException(
                        "No training plan has been selected yet. Please choose a plan first."));
        return planRepository.findById(selection.getPlanId())
                .orElseThrow(() -> new PlanDataException("Saved plan " + selection.getPlanId()
                        + " no longer exists. Please choose a plan again."));
    }

    /**
     * 用当前已选计划记录一次训练。
     *
     * @param date                          训练日期，不能是未来
     * @param dayNumber                     计划的训练日编号
     * @param actualSetsByExerciseNumber    key 为当天动作序号（从 1 开始），
     *                                      value 为各组的实际数量，列表长度即实际组数
     * @return 已保存的训练记录
     */
    public TrainingSession recordSession(LocalDate date, int dayNumber,
                                         Map<Integer, List<Integer>> actualSetsByExerciseNumber) {
        return recordSession(date, dayNumber, actualSetsByExerciseNumber, Map.of());
    }

    public TrainingSession recordSession(LocalDate date, int dayNumber,
                                         Map<Integer, List<Integer>> actualSetsByExerciseNumber,
                                         Map<Integer, ExerciseFeeling> feelingsByExerciseNumber) {
        requireRecordableDate(date);
        TrainingPlan plan = getSelectedPlan();
        List<ExerciseResult> results = buildResults(plan, dayNumber, actualSetsByExerciseNumber,
                feelingsByExerciseNumber);
        TrainingSession session = TrainingSession.create(date, plan.getId(), dayNumber, results);
        sessionStore.save(session);
        return session;
    }

    /** 本地保存的全部训练记录，含以前选过的其他计划；训练日期从新到旧，同一天按 sessionId 排序。 */
    public List<TrainingSession> history() {
        List<TrainingSession> sessions = new ArrayList<>(sessionStore.findAll());
        sessions.sort(Comparator.comparing(TrainingSession::getDate).reversed()
                .thenComparing(TrainingSession::getSessionId));
        return List.copyOf(sessions);
    }

    /**
     * 某条历史记录原来所属的完整计划，不依赖用户当前选择的计划。
     *
     * @throws InvalidInputException sessionId 为空、格式非法或找不到对应记录
     * @throws PlanDataException     原记录的计划已不在当前计划数据中，原因与 correctSession 一致
     */
    public TrainingPlan getPlanForSession(String sessionId) {
        return planOf(findSession(sessionId));
    }

    /**
     * 更正一条已有记录：按原记录的 planId 加载原计划重新校验，保留原 sessionId 覆盖保存。
     *
     * @return 覆盖保存后的训练记录
     */
    public TrainingSession correctSession(String sessionId, LocalDate date, int dayNumber,
                                          Map<Integer, List<Integer>> actualSetsByExerciseNumber) {
        TrainingSession original = findSession(sessionId);
        PlanDay day = findDay(planOf(original), dayNumber);
        Map<Integer, ExerciseFeeling> previousFeelings = new java.util.HashMap<>();
        for (int index = 0; index < day.getExercises().size(); index++) {
            int exerciseNumber = index + 1;
            String exerciseId = day.getExercises().get(index).getExerciseId();
            original.getResults().stream()
                    .filter(result -> result.getExerciseId().equals(exerciseId)
                            && result.getFeeling() != null)
                    .findFirst().ifPresent(result -> previousFeelings.put(exerciseNumber, result.getFeeling()));
        }
        return correctSession(sessionId, date, dayNumber, actualSetsByExerciseNumber,
                previousFeelings);
    }

    public TrainingSession correctSession(String sessionId, LocalDate date, int dayNumber,
                                          Map<Integer, List<Integer>> actualSetsByExerciseNumber,
                                          Map<Integer, ExerciseFeeling> feelingsByExerciseNumber) {
        TrainingSession original = findSession(sessionId);
        requireRecordableDate(date);
        TrainingPlan plan = planOf(original);
        List<ExerciseResult> results = buildResults(plan, dayNumber, actualSetsByExerciseNumber,
                feelingsByExerciseNumber);
        TrainingSession corrected = new TrainingSession(original.getSessionId(), date,
                original.getPlanId(), dayNumber, results);
        sessionStore.save(corrected);
        return corrected;
    }

    /** 原记录所属的计划；找不到时的原因与 getPlanForSession 共用同一句英文说明。 */
    private TrainingPlan planOf(TrainingSession session) {
        return planRepository.findById(session.getPlanId())
                .orElseThrow(() -> new PlanDataException("Plan " + session.getPlanId()
                        + " of the original session no longer exists, so the session cannot be corrected."));
    }

    private TrainingSession findSession(String sessionId) {
        if (sessionId == null || sessionId.isBlank()) {
            throw new InvalidInputException("A session ID is required to correct a training session.");
        }
        Optional<TrainingSession> found;
        try {
            found = sessionStore.findById(sessionId.trim());
        } catch (IllegalArgumentException e) {
            // 文件存储把非 UUID 的 ID 当作非法参数，这里统一成用户可读的输入错误
            found = Optional.empty();
        }
        return found.orElseThrow(() -> new InvalidInputException(
                "Training session not found: " + sessionId + "."));
    }

    /** 校验日期并建立动作结果；全部通过后才由调用方创建并保存记录。 */
    private List<ExerciseResult> buildResults(TrainingPlan plan, int dayNumber,
                                              Map<Integer, List<Integer>> actualSetsByExerciseNumber,
                                              Map<Integer, ExerciseFeeling> feelingsByExerciseNumber) {
        if (actualSetsByExerciseNumber == null || actualSetsByExerciseNumber.isEmpty()) {
            throw new InvalidInputException("A training session needs at least one exercise.");
        }
        PlanDay day = findDay(plan, dayNumber);
        List<Exercise> exercises = day.getExercises();
        requireValidEntries(actualSetsByExerciseNumber, exercises.size());

        List<ExerciseResult> results = new ArrayList<>();
        for (int index = 0; index < exercises.size(); index++) {
            int exerciseNumber = index + 1;
            List<Integer> amounts = actualSetsByExerciseNumber.get(exerciseNumber);
            if (amounts == null) {
                continue;
            }
            Exercise exercise = exercises.get(index);
            List<SetResult> sets = new ArrayList<>();
            for (int i = 0; i < amounts.size(); i++) {
                sets.add(new SetResult(i + 1, amounts.get(i)));
            }
            results.add(new ExerciseResult(exercise.getExerciseId(),
                    exercise.getName(), exercise.getUnit(), sets,
                    feelingsByExerciseNumber == null ? null
                            : feelingsByExerciseNumber.get(exerciseNumber)));
        }
        return results;
    }

    private static PlanDay findDay(TrainingPlan plan, int dayNumber) {
        for (PlanDay day : plan.getDays()) {
            if (day.getDayNumber() == dayNumber) {
                return day;
            }
        }
        throw new InvalidInputException("Plan " + plan.getId() + " has no training day " + dayNumber + ".");
    }

    /** 动作编号必须落在当天范围内，且每个被记录的动作至少一组正整数。 */
    private static void requireValidEntries(Map<Integer, List<Integer>> actualSetsByExerciseNumber,
                                            int exerciseCount) {
        for (Map.Entry<Integer, List<Integer>> entry : actualSetsByExerciseNumber.entrySet()) {
            Integer exerciseNumber = entry.getKey();
            if (exerciseNumber == null || exerciseNumber < 1 || exerciseNumber > exerciseCount) {
                throw new InvalidInputException("Exercise number " + exerciseNumber
                        + " is outside 1-" + exerciseCount + " for this training day.");
            }
            List<Integer> amounts = entry.getValue();
            if (amounts == null || amounts.isEmpty()) {
                throw new InvalidInputException("Exercise " + exerciseNumber
                        + " needs at least one completed set.");
            }
            for (int i = 0; i < amounts.size(); i++) {
                Integer amount = amounts.get(i);
                if (amount == null || amount < 1) {
                    throw new InvalidInputException("Actual amount for exercise " + exerciseNumber
                            + ", set " + (i + 1) + " must be a positive number.");
                }
            }
        }
    }

    private static void requireRecordableDate(LocalDate date) {
        if (date == null) {
            throw new InvalidInputException("Training date must not be null.");
        }
        if (date.isAfter(LocalDate.now())) {
            throw new InvalidInputException("Training date must not be in the future, but was " + date + ".");
        }
    }

}
