package com.fitnessplanner.ui;

import com.fitnessplanner.exception.PlanDataException;
import com.fitnessplanner.model.TrainingSession;
import com.fitnessplanner.service.TrainingFeedbackService;
import com.fitnessplanner.service.TrainingLogService;

import java.util.List;

/**
 * 训练记录保存后的反馈界面：显示本次完成的动作数与组数、历史累计训练次数和一句鼓励语。
 * <p>
 * 由调用方在记录保存成功后传入那条 TrainingSession，本类不负责保存，也不写入任何数据。
 * 历史读取失败时只说「反馈显示不出来」，并明确训练记录本身已经保存，
 * 不把它说成保存失败；错误只打印一行原因，不打印堆栈。
 */
public class TrainingFeedbackScreen {

    private final ConsoleIO io;
    private final TrainingLogService logService;
    private final TrainingFeedbackService feedbackService;

    public TrainingFeedbackScreen(ConsoleIO io, TrainingLogService logService,
                                  TrainingFeedbackService feedbackService) {
        this.io = io;
        this.logService = logService;
        this.feedbackService = feedbackService;
    }

    /**
     * 显示刚保存的训练记录对应的反馈。
     *
     * @param savedSession 刚成功保存的记录；历史读取失败时只提示反馈不可用
     */
    public void showFeedback(TrainingSession savedSession) {
        List<TrainingSession> history;
        try {
            history = logService.history();
        } catch (PlanDataException e) {
            printFeedbackUnavailable(e);
            return;
        }

        TrainingFeedbackService.Feedback feedback = feedbackService.summarize(savedSession, history);

        io.printHeading("Training feedback");
        io.println("Exercises completed: " + feedback.exerciseCount());
        io.println("Sets completed: " + feedback.totalSetCount());
        io.println("Training sessions recorded so far: " + feedback.totalSessionCount());
        io.println();
        io.println(feedback.encouragement());
    }

    /** 只说明反馈显示失败；刚保存的记录不受影响，避免用户误以为保存出错。 */
    private void printFeedbackUnavailable(RuntimeException e) {
        io.println();
        io.println("Could not show the training feedback.");
        io.println("Reason: " + e.getMessage());
        io.println("Your training session was saved successfully; only the feedback is unavailable.");
    }
}
