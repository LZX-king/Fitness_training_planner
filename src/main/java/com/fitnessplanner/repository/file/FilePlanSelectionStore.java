package com.fitnessplanner.repository.file;

import com.fitnessplanner.exception.PlanDataException;
import com.fitnessplanner.model.SelectedPlan;
import com.fitnessplanner.repository.PlanSelectionStore;

import java.io.IOException;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.NoSuchFileException;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * 把用户的选定计划存成本地文本文件，默认 data/selected-plan.txt。
 * <p>
 * 格式是一行一个 key=value，便于人工查看和手工清空：
 * <pre>
 * plan_id=BM05
 * plan_name=Upper Lower Strength 60
 * user_name=Alex
 * saved_at=2026-10-01 14:30:05
 * </pre>
 * <p>
 * 保存沿用训练记录模块的做法：先写同目录的本次专用临时文件，完整关闭后再原子替换目标文件，
 * 失败时原存档保持不变；文件系统不支持原子替换时明确报错，不退回到直接覆盖。
 * <p>
 * 读取区分两种情况：只有目标文件确实不存在（读取抛出 NoSuchFileException）时返回 empty
 * （用户还没选过计划）；文件存在但不可读（含被拒绝访问）、缺少 plan_id/saved_at 或时间格式
 * 错误时抛 PlanDataException，不再把损坏的存档误当作「从未选过计划」。
 */
public class FilePlanSelectionStore implements PlanSelectionStore {

    /** 默认存档位置，相对于程序的工作目录。该目录已在 .gitignore 中。 */
    public static final String DEFAULT_PATH = "data/selected-plan.txt";

    private static final DateTimeFormatter TIMESTAMP =
            DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    private static final String KEY_PLAN_ID = "plan_id";
    private static final String KEY_PLAN_NAME = "plan_name";
    private static final String KEY_USER_NAME = "user_name";
    private static final String KEY_SAVED_AT = "saved_at";

    private final Path file;

    public FilePlanSelectionStore() {
        this(Paths.get(DEFAULT_PATH));
    }

    /** 允许指定存档路径，便于测试。 */
    public FilePlanSelectionStore(Path file) {
        this.file = file;
    }

    public Path getFile() {
        return file;
    }

    @Override
    public void save(SelectedPlan selection) {
        StringBuilder content = new StringBuilder();
        content.append(KEY_PLAN_ID).append('=').append(selection.getPlanId()).append(System.lineSeparator());
        content.append(KEY_PLAN_NAME).append('=').append(selection.getPlanName()).append(System.lineSeparator());
        content.append(KEY_USER_NAME).append('=').append(selection.getUserName()).append(System.lineSeparator());
        content.append(KEY_SAVED_AT).append('=').append(selection.getFormattedTimestamp())
                .append(System.lineSeparator());

        Path temp = null;
        Path parent = file.getParent();
        Path directory = parent != null ? parent : Paths.get(".");
        try {
            if (parent != null) {
                Files.createDirectories(parent);
            }
            // 先写目标文件所在目录内的本次专用临时文件，完整写入并关闭后再整体替换目标文件：
            // 中途失败时原存档保持原样，也不会出现半写状态的存档（临时文件后缀为 .tmp）
            String prefix = file.getFileName().toString() + "-";
            if (prefix.length() < 3) {
                prefix = "tmp-" + prefix;
            }
            temp = Files.createTempFile(directory, prefix, ".tmp");
            try (Writer writer = Files.newBufferedWriter(temp, StandardCharsets.UTF_8)) {
                writer.write(content.toString());
            }
            Files.move(temp, file, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
        } catch (AtomicMoveNotSupportedException e) {
            // 不支持原子替换的文件系统：明确失败并保留原存档，不回退为直接覆盖
            throw new PlanDataException("Could not save your selected plan to " + file
                    + ": this filesystem does not support an atomic replace, so the saved file was left unchanged.", e);
        } catch (IOException e) {
            throw new PlanDataException("Could not save your selected plan to " + file + ".", e);
        } finally {
            deleteTempQuietly(temp);
        }
    }

    /** 只清理本次 save() 自己创建的临时文件；清理失败不掩盖原始异常，也不动任何已有文件。 */
    private static void deleteTempQuietly(Path temp) {
        if (temp == null) {
            return;
        }
        try {
            Files.deleteIfExists(temp);
        } catch (IOException e) {
            // 残留的 .tmp 不会被 load() 当作存档，可安全忽略
        }
    }

    /**
     * 读取已保存的选定计划。
     * <p>
     * 直接尝试读取，不用 {@code Files.exists()} 预判：那个方法在无法确定文件状态时也会返回
     * false，会把「不可读」误判成「不存在」。只有读取确实抛出 NoSuchFileException 才算没有存档。
     *
     * @return 目标文件确实不存在时返回 empty；文件存在且有效时返回存档内容
     * @throws PlanDataException 文件存在但不可读（含访问被拒绝）、缺少必需的 plan_id/saved_at，
     *                           或 saved_at 不是合法时间格式
     */
    @Override
    public Optional<SelectedPlan> load() {
        List<String> lines;
        try {
            lines = Files.readAllLines(file, StandardCharsets.UTF_8);
        } catch (NoSuchFileException e) {
            // 只有文件确实不存在时才当作「还没选过计划」
            return Optional.empty();
        } catch (IOException e) {
            throw new PlanDataException("Could not read your saved plan selection from " + file + ".", e);
        } catch (SecurityException e) {
            // 访问被拒绝：这是「读不了」，不是「没有存档」
            throw new PlanDataException("Could not read your saved plan selection from " + file
                    + ": access to the file was denied.", e);
        }

        Map<String, String> values = new HashMap<>();
        for (String line : lines) {
            int separator = line.indexOf('=');
            if (separator > 0) {
                values.put(line.substring(0, separator).trim(), line.substring(separator + 1).trim());
            }
        }

        String planId = values.get(KEY_PLAN_ID);
        if (planId == null || planId.isBlank()) {
            throw new PlanDataException("The saved plan selection in " + file + " has no valid "
                    + KEY_PLAN_ID + " value. Please choose a plan again.");
        }

        String savedAt = values.get(KEY_SAVED_AT);
        if (savedAt == null || savedAt.isBlank()) {
            throw new PlanDataException("The saved plan selection in " + file + " is missing the "
                    + KEY_SAVED_AT + " timestamp. Please choose a plan again.");
        }

        LocalDateTime savedAtTime;
        try {
            savedAtTime = LocalDateTime.parse(savedAt, TIMESTAMP);
        } catch (DateTimeParseException e) {
            throw new PlanDataException("The " + KEY_SAVED_AT + " value in " + file
                    + " is not a valid timestamp: \"" + savedAt + "\". Please choose a plan again.", e);
        }

        // plan_name / user_name 不是必需字段：旧存档缺少时沿用原行为，回退到 planId 与空串
        return Optional.of(new SelectedPlan(
                planId,
                values.getOrDefault(KEY_PLAN_NAME, planId),
                values.getOrDefault(KEY_USER_NAME, ""),
                savedAtTime));
    }
}
