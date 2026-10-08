package com.fitnessplanner.service;

import com.fitnessplanner.exception.InvalidInputException;
import com.fitnessplanner.model.ExerciseResult;
import com.fitnessplanner.model.TrainingSession;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.temporal.TemporalAdjusters;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * 训练记录保存后的反馈：本次完成了多少动作、多少组，以及历史累计的训练次数与一句鼓励语。
 * <p>
 * 统计只数「动作数」和「组数」，从不相加各组的实际数量——不同动作的单位
 * （reps / seconds / meters / minutes / runs）不能混在一起求和。
 * <p>
 * 累计次数按 sessionId 去重：更正记录沿用原 ID 覆盖保存，重复传入同一条
 * 或列表里出现重复项都不会把次数算多。
 * <p>
 * 鼓励语只描述已记录的行为与坚持本身，不声称体能、体重或健康有改善，
 * 也不计算连续训练天数。本服务不读写任何存储，输入输出都在内存里完成。
 */
public class TrainingFeedbackService {

    /** 一次反馈的完整内容；record 本身不可变，数字与文案一一对应。 */
    public record Feedback(int exerciseCount, int totalSetCount, int totalSessionCount,
                           String encouragement) {
    }

    /**
     * 汇总刚保存的一条训练记录与保存后的历史列表。
     *
     * @param savedSession 刚成功保存的记录，必须非 null
     * @param history      保存后的历史（通常来自 {@link TrainingLogService#history()}），可为 null，按空列表处理
     * @return 本次动作数、总组数、去重后的累计训练次数与鼓励语
     * @throws InvalidInputException savedSession 为 null
     */
    public Feedback summarize(TrainingSession savedSession, List<TrainingSession> history) {
        if (savedSession == null) {
            throw new InvalidInputException("A training session is required to show feedback.");
        }

        int totalSetCount = 0;
        for (ExerciseResult result : savedSession.getResults()) {
            totalSetCount += result.getSets().size();
        }

        Set<String> sessionIds = new LinkedHashSet<>();
        if (history != null) {
            for (TrainingSession session : history) {
                if (session != null) {
                    sessionIds.add(session.getSessionId());
                }
            }
        }
        // 刚保存的这条也要算一次：即使调用方给的列表没包含它，次数也不会少算
        sessionIds.add(savedSession.getSessionId());

        int totalSessionCount = sessionIds.size();
        return new Feedback(savedSession.getResults().size(), totalSetCount, totalSessionCount,
                encouragement(totalSessionCount));
    }

    /** 累计次数的三档鼓励语：首次、2-4 次、5 次及以上。 */
    private static String encouragement(int totalSessionCount) {
        if (totalSessionCount < 2) {
            return "First session recorded - the habit starts here.";
        }
        if (totalSessionCount < 5) {
            return String.format("You have recorded %d sessions so far. Sticking with it is what counts.",
                    totalSessionCount);
        }
        return String.format("You have recorded %d sessions. Keeping this record going is a habit worth having.",
                totalSessionCount);
    }

    /** 本周的训练完成情况；completedDays 是真实完成天数，可超过 plannedDaysPerWeek，不截断。 */
    public record WeeklyProgress(int completedDays, int plannedDaysPerWeek) {
    }

    /**
     * 统计 referenceDate 所在自然周（周一至周日）内、与 savedSession 同一计划且截至
     * referenceDate 已完成的训练日数。
     * <p>
     * 统计前先按 sessionId 去重（savedSession 对自己的 ID 优先，历史中的重复 ID 只取首次出现），
     * 再按日期去重：同一天有多条记录仍只算一天。只统计计划 ID 与 savedSession 相同、
     * 且落在本周周一至 referenceDate 之间的日期；之后的未来日期、其他计划的记录以及
     * 各组实际数量都不参与计算。savedSession 即使不在 history 里也会被纳入。
     * <p>
     * 本方法不读写存储，也从不调用 {@link LocalDate#now()}——当前日期由调用方通过
     * referenceDate 传入，便于跨周、跨年测试与复用。
     *
     * @param savedSession      刚保存的记录，用于确定计划 ID，并作为其自身 ID 的首选版本
     * @param history           历史记录（通常来自 {@link TrainingLogService#history()}），可为 null，按空列表处理
     * @param plannedDaysPerWeek 计划每周训练天数，合法范围 1-7
     * @param referenceDate     判定"本周"的基准日期
     * @return 本周去重后的完成天数与计划天数
     * @throws InvalidInputException savedSession 或 referenceDate 为 null，或 plannedDaysPerWeek 不在 1-7
     */
    public WeeklyProgress summarizeWeek(TrainingSession savedSession, List<TrainingSession> history,
                                        int plannedDaysPerWeek, LocalDate referenceDate) {
        if (savedSession == null) {
            throw new InvalidInputException("A training session is required to summarize the week.");
        }
        if (referenceDate == null) {
            throw new InvalidInputException("A reference date is required to summarize the week.");
        }
        if (plannedDaysPerWeek < 1 || plannedDaysPerWeek > 7) {
            throw new InvalidInputException("Planned training days per week must be between 1 and 7, but was "
                    + plannedDaysPerWeek + ".");
        }

        LocalDate monday = referenceDate.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY));

        Map<String, TrainingSession> byId = new LinkedHashMap<>();
        byId.put(savedSession.getSessionId(), savedSession);
        if (history != null) {
            for (TrainingSession session : history) {
                if (session != null) {
                    byId.putIfAbsent(session.getSessionId(), session);
                }
            }
        }

        Set<LocalDate> completedDates = new LinkedHashSet<>();
        for (TrainingSession session : byId.values()) {
            LocalDate date = session.getDate();
            if (session.getPlanId().equals(savedSession.getPlanId())
                    && !date.isBefore(monday) && !date.isAfter(referenceDate)) {
                completedDates.add(date);
            }
        }

        return new WeeklyProgress(completedDates.size(), plannedDaysPerWeek);
    }
}
