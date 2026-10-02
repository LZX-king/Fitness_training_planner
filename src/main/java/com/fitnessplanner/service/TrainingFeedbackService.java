package com.fitnessplanner.service;

import com.fitnessplanner.exception.InvalidInputException;
import com.fitnessplanner.model.ExerciseResult;
import com.fitnessplanner.model.TrainingSession;

import java.util.LinkedHashSet;
import java.util.List;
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
}
