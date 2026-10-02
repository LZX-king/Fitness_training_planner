package com.fitnessplanner.ui;

import com.fitnessplanner.exception.InvalidInputException;
import com.fitnessplanner.exception.PlanDataException;
import com.fitnessplanner.model.Exercise;
import com.fitnessplanner.model.ExerciseResult;
import com.fitnessplanner.model.PlanDay;
import com.fitnessplanner.model.SetResult;
import com.fitnessplanner.model.TrainingPlan;
import com.fitnessplanner.model.TrainingSession;
import com.fitnessplanner.service.TrainingFeedbackService;
import com.fitnessplanner.service.TrainingLogService;

import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.OptionalInt;

/**
 * 训练记录的 CUI：录入一次训练的实际完成情况，以及查看历史记录。
 * <p>
 * 本类只负责交互：显示、友好重问、把结果整理成 service 需要的形状；
 * 所有读写都经过 {@link TrainingLogService}，界面不直接接触文件与仓库实现。
 * 最终校验仍由 service 负责，这里不复制业务规则。
 * <p>
 * 输入约定与项目其余部分一致：任意提示下输入 Q（或 quit）即取消本次录入并返回，
 * 输入流结束同样按取消处理，都不会保存半条记录。
 */
public class TrainingLogScreen {

    /** 单个动作允许录入的最大实际组数。 */
    private static final int MAX_SETS = 99;

    /** 单组实际数量的上限；服务层只要求正整数，这里给界面一个明确范围。 */
    private static final int MAX_AMOUNT = 1_000_000;

    private static final int EXERCISE_COLUMN_WIDTH = 32;

    private final ConsoleIO io;
    private final TrainingLogService service;
    private final TrainingFeedbackScreen feedbackScreen;

    public TrainingLogScreen(ConsoleIO io, TrainingLogService service) {
        this.io = io;
        this.service = service;
        // 反馈界面复用同一个 ConsoleIO 与服务；构造方法签名保持不变，由本类自行装配
        this.feedbackScreen = new TrainingFeedbackScreen(io, service, new TrainingFeedbackService());
    }

    /**
     * 用当前已选计划录入一次训练：日期 → 训练日 → 逐个动作逐组录入 → 确认 → 保存。
     * 中途退出、全部跳过或确认放弃时都不保存。
     */
    public void recordSession() {
        TrainingPlan plan;
        try {
            plan = service.getSelectedPlan();
        } catch (InvalidInputException | PlanDataException e) {
            printError("Could not start a training session.", e);
            return;
        }

        io.printHeading("Record a training session");
        io.println("Selected plan: " + plan.getId() + " " + plan.getName());

        Optional<PendingEntry> entry = readPendingEntry(plan,
                "Training date [YYYY-MM-DD, press Enter for today]", LocalDate.now(),
                "Save this session? [Y/N]", "Session cancelled. Nothing was saved.");
        if (entry.isEmpty()) {
            return;
        }

        TrainingSession session;
        try {
            session = service.recordSession(entry.get().date(), entry.get().day().getDayNumber(),
                    entry.get().actualSets());
        } catch (InvalidInputException | PlanDataException e) {
            printError("Could not save the training session.", e);
            return;
        }
        io.println();
        io.println("Training session saved.");
        io.println("Session ID: " + session.getSessionId());

        // 只有保存成功后才显示反馈；取消、全部跳过或保存失败都不会走到这里
        feedbackScreen.showFeedback(session);
    }

    /**
     * 更正一条历史记录：选择记录 → 重新录入 → 确认，保存时沿用原 sessionId。
     * 中途退出、全部跳过或放弃时原记录保持不变。
     */
    public void correctSession() {
        List<TrainingSession> sessions;
        try {
            sessions = service.history();
        } catch (InvalidInputException | PlanDataException e) {
            printError("Could not read the training history.", e);
            return;
        }

        if (sessions.isEmpty()) {
            io.println();
            io.println("No training sessions are available to correct.");
            return;
        }

        Optional<TrainingSession> selected = selectSession(sessions);
        if (selected.isEmpty()) {
            return;
        }
        TrainingSession original = selected.get();

        TrainingPlan plan;
        try {
            plan = service.getPlanForSession(original.getSessionId());
        } catch (InvalidInputException | PlanDataException e) {
            printError("Could not load the original plan.", e);
            return;
        }

        io.printHeading("Correct a training session");
        io.println("Session ID: " + original.getSessionId());
        io.println("Original date: " + original.getDate());
        io.println("Original plan: " + original.getPlanId());
        io.println("Original training day: D" + original.getDayNumber());

        Optional<PendingEntry> entry = readPendingEntry(plan,
                "Training date [YYYY-MM-DD, press Enter to keep " + original.getDate() + "]",
                original.getDate(), "Save these corrections? [Y/N]",
                "Corrections cancelled. Original session was not changed.");
        if (entry.isEmpty()) {
            return;
        }

        TrainingSession corrected;
        try {
            corrected = service.correctSession(original.getSessionId(), entry.get().date(),
                    entry.get().day().getDayNumber(), entry.get().actualSets());
        } catch (InvalidInputException | PlanDataException e) {
            printError("Could not save the corrections.", e);
            return;
        }
        io.println();
        io.println("Training session corrected.");
        io.println("Session ID: " + corrected.getSessionId());
    }

    /**
     * 录入与更正共用的主流程：日期 → 训练日 → 逐组录入 → 摘要 → 确认。
     * 只有日期提示、确认提示和放弃提示因场景而异，录入规则两处完全一致。
     *
     * @return 用户确认后的完整录入；取消、全部跳过或放弃时返回 empty
     */
    private Optional<PendingEntry> readPendingEntry(TrainingPlan plan, String datePrompt,
                                                    LocalDate defaultDate, String confirmPrompt,
                                                    String cancelMessage) {
        Optional<LocalDate> date = readDate(datePrompt, defaultDate);
        if (date.isEmpty()) {
            return Optional.empty();
        }

        Optional<PlanDay> day = selectDay(plan);
        if (day.isEmpty()) {
            return Optional.empty();
        }
        printDay(day.get());

        Optional<Map<Integer, List<Integer>>> completed = readCompletedExercises(day.get());
        if (completed.isEmpty()) {
            return Optional.empty();
        }
        Map<Integer, List<Integer>> actualSets = completed.get();
        if (actualSets.isEmpty()) {
            io.println();
            io.println("No exercises were completed. Nothing was saved.");
            return Optional.empty();
        }

        printSummary(date.get(), plan, day.get(), actualSets);
        Optional<Boolean> confirmed = confirm(confirmPrompt);
        if (confirmed.isEmpty()) {
            return Optional.empty();
        }
        if (!confirmed.get()) {
            io.println(cancelMessage);
            return Optional.empty();
        }
        return Optional.of(new PendingEntry(date.get(), day.get(), actualSets));
    }

    /** 界面收集到的一次完整录入：日期、训练日与每个动作的各组数量。 */
    private record PendingEntry(LocalDate date, PlanDay day, Map<Integer, List<Integer>> actualSets) {
    }

    /** 列出历史记录并读取列表编号；顺序沿用 service.history()，不在界面重排。 */
    private Optional<TrainingSession> selectSession(List<TrainingSession> sessions) {
        for (int i = 0; i < sessions.size(); i++) {
            TrainingSession session = sessions.get(i);
            int exerciseCount = session.getResults().size();
            io.println(String.format("[%d] %s | %s | D%d | %d %s",
                    i + 1, session.getDate(), session.getPlanId(), session.getDayNumber(),
                    exerciseCount, exerciseCount == 1 ? "exercise" : "exercises"));
        }

        OptionalInt choice = readInt("Select a session to correct [1-" + sessions.size() + "]",
                1, sessions.size());
        if (choice.isEmpty()) {
            return Optional.empty();
        }
        return Optional.of(sessions.get(choice.getAsInt() - 1));
    }

    /** 按 service 给出的顺序显示全部训练记录；没有记录时给出提示。 */
    public void showHistory() {
        List<TrainingSession> sessions;
        try {
            sessions = service.history();
        } catch (PlanDataException e) {
            printError("Could not read the training history.", e);
            return;
        }

        if (sessions.isEmpty()) {
            io.println();
            io.println("No training sessions have been recorded yet.");
            return;
        }

        for (int i = 0; i < sessions.size(); i++) {
            printSession(i + 1, sessions.get(i));
        }
    }

    /** 读取训练日期；直接回车取 defaultDate，未来日期与格式错误都会重新询问。 */
    private Optional<LocalDate> readDate(String prompt, LocalDate defaultDate) {
        while (true) {
            Optional<String> input = io.readLine(prompt);
            if (input.isEmpty()) {
                return Optional.empty();
            }
            String value = input.get();
            if (value.isEmpty()) {
                return Optional.of(defaultDate);
            }

            LocalDate date;
            try {
                date = LocalDate.parse(value);
            } catch (DateTimeParseException e) {
                io.println("Invalid input: \"" + value + "\" is not a date. "
                        + "Please use the format YYYY-MM-DD, for example 2026-10-02.");
                continue;
            }
            if (date.isAfter(LocalDate.now())) {
                io.println("Invalid input: " + date + " is in the future. "
                        + "Please enter today or an earlier date.");
                continue;
            }
            return Optional.of(date);
        }
    }

    /**
     * 列出计划的训练日并读取列表编号。
     * 返回列表编号对应的 PlanDay，日号以 PlanDay.getDayNumber() 为准，不假设等于列表下标。
     */
    private Optional<PlanDay> selectDay(TrainingPlan plan) {
        List<PlanDay> days = plan.getDays();
        io.printHeading("Choose a training day");
        for (int i = 0; i < days.size(); i++) {
            io.println(String.format("[%d] %s", i + 1, days.get(i).getTitle()));
        }

        OptionalInt choice = readInt("Select a training day [1-" + days.size() + "]", 1, days.size());
        if (choice.isEmpty()) {
            return Optional.empty();
        }
        return Optional.of(days.get(choice.getAsInt() - 1));
    }

    /** 显示选中训练日的预设动作：编号、名称、计划剂量、器材，备注非空时一并显示。 */
    private void printDay(PlanDay day) {
        io.printHeading(day.getTitle());
        List<Exercise> exercises = day.getExercises();
        for (int i = 0; i < exercises.size(); i++) {
            Exercise exercise = exercises.get(i);
            io.println(String.format("  %2d. %-" + EXERCISE_COLUMN_WIDTH + "s %s",
                    i + 1, exercise.getName(), exercise.getDosage()));
            io.println("      equipment: " + exercise.getEquipment());
            if (!exercise.getNote().isBlank()) {
                io.println("      note: " + exercise.getNote());
            }
        }
    }

    /**
     * 按计划顺序逐个动作询问实际完成情况。
     * 输入 0 表示跳过该动作，跳过的动作不进 Map；用户中途退出时返回 empty，
     * 之前输入的数据全部丢弃。
     */
    private Optional<Map<Integer, List<Integer>>> readCompletedExercises(PlanDay day) {
        List<Exercise> exercises = day.getExercises();
        Map<Integer, List<Integer>> actualSets = new LinkedHashMap<>();

        for (int i = 0; i < exercises.size(); i++) {
            Exercise exercise = exercises.get(i);
            OptionalInt setCount = readInt("Completed sets for " + exercise.getName() + " [0 to skip]",
                    0, MAX_SETS);
            if (setCount.isEmpty()) {
                return Optional.empty();
            }
            if (setCount.getAsInt() == 0) {
                continue;
            }

            List<Integer> amounts = new ArrayList<>();
            for (int set = 1; set <= setCount.getAsInt(); set++) {
                OptionalInt amount = readInt("Actual " + exercise.getUnit() + " for set " + set,
                        1, MAX_AMOUNT);
                if (amount.isEmpty()) {
                    return Optional.empty();
                }
                amounts.add(amount.getAsInt());
            }
            actualSets.put(i + 1, amounts);
        }
        return Optional.of(actualSets);
    }

    /** 保存前的确认摘要，动作按计划顺序列出，单位只在每组数量末尾出现一次。 */
    private void printSummary(LocalDate date, TrainingPlan plan, PlanDay day,
                              Map<Integer, List<Integer>> actualSets) {
        io.printHeading("Session summary");
        io.println("Date: " + date);
        io.println("Plan: " + plan.getId());
        io.println("Training day: " + day.getTitle());

        List<Exercise> exercises = day.getExercises();
        for (int i = 0; i < exercises.size(); i++) {
            List<Integer> amounts = actualSets.get(i + 1);
            if (amounts == null) {
                continue;
            }
            Exercise exercise = exercises.get(i);
            io.println(formatLine(exercise.getName(), amounts, exercise.getUnit()));
        }
    }

    private void printSession(int number, TrainingSession session) {
        io.printHeading("Session " + number);
        io.println("Date: " + session.getDate());
        io.println("Plan: " + session.getPlanId());
        io.println("Training day: D" + session.getDayNumber());
        io.println("Session ID: " + session.getSessionId());
        for (ExerciseResult result : session.getResults()) {
            io.println(formatLine(result));
        }
    }

    private static String formatLine(ExerciseResult result) {
        List<Integer> amounts = new ArrayList<>();
        for (SetResult set : result.getSets()) {
            amounts.add(set.getActualAmount());
        }
        return formatLine(result.getExerciseName(), amounts, result.getUnit());
    }

    /** 形如 "Air Squats: 12, 11, 10 reps"。 */
    private static String formatLine(String exerciseName, List<Integer> amounts, String unit) {
        StringBuilder line = new StringBuilder(exerciseName).append(": ");
        for (int i = 0; i < amounts.size(); i++) {
            if (i > 0) {
                line.append(", ");
            }
            line.append(amounts.get(i));
        }
        return line.append(' ').append(unit).toString();
    }

    /** 读取 Y/N 确认；其他输入重新询问，退出时返回 empty。 */
    private Optional<Boolean> confirm(String prompt) {
        while (true) {
            Optional<String> input = io.readLine(prompt);
            if (input.isEmpty()) {
                return Optional.empty();
            }
            String value = input.get();
            if (value.equalsIgnoreCase("Y")) {
                return Optional.of(true);
            }
            if (value.equalsIgnoreCase("N")) {
                return Optional.of(false);
            }
            io.println("Invalid input: please answer Y or N.");
        }
    }

    /**
     * 读取 [min, max] 内的整数。
     * 提示文本由调用方给全（例如带 "[0 to skip]" 或动作单位），因此不用
     * {@link ConsoleIO#readIntInRange} 固定的 "[min-max]" 后缀；
     * 解析失败与超范围的处理方式与之保持一致。
     */
    private OptionalInt readInt(String prompt, int min, int max) {
        while (true) {
            Optional<String> input = io.readLine(prompt);
            if (input.isEmpty()) {
                return OptionalInt.empty();
            }
            String value = input.get();
            if (value.isEmpty()) {
                io.println("Invalid input: nothing was entered. Please try again.");
                continue;
            }

            int number;
            try {
                number = Integer.parseInt(value);
            } catch (NumberFormatException e) {
                io.println("Invalid input: \"" + value + "\" is not a whole number. Please try again.");
                continue;
            }
            if (number < min || number > max) {
                io.println("Invalid input: " + number + " is out of range. "
                        + "Please enter a whole number between " + min + " and " + max + ".");
                continue;
            }
            return OptionalInt.of(number);
        }
    }

    /** 与 Main 的错误提示一致：一句说明加一行原因，不打印堆栈。 */
    private void printError(String headline, RuntimeException e) {
        io.println();
        io.println(headline);
        io.println("Reason: " + e.getMessage());
    }
}
