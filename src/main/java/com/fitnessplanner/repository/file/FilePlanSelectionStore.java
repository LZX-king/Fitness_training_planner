package com.fitnessplanner.repository.file;

import com.fitnessplanner.exception.PlanDataException;
import com.fitnessplanner.model.SelectedPlan;
import com.fitnessplanner.repository.PlanSelectionStore;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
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
 * 文件损坏或缺失时按「没有存档」处理并返回 empty，不抛异常——
 * 这只是用户状态，重新选一次即可，不该因此挡住整个程序启动。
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

        try {
            Path parent = file.getParent();
            if (parent != null) {
                Files.createDirectories(parent);
            }
            Files.writeString(file, content.toString(), StandardCharsets.UTF_8);
        } catch (IOException e) {
            throw new PlanDataException("Could not save your selected plan to " + file + ".", e);
        }
    }

    @Override
    public Optional<SelectedPlan> load() {
        if (!Files.isRegularFile(file)) {
            return Optional.empty();
        }

        try {
            List<String> lines = Files.readAllLines(file, StandardCharsets.UTF_8);
            Map<String, String> values = new HashMap<>();
            for (String line : lines) {
                int separator = line.indexOf('=');
                if (separator > 0) {
                    values.put(line.substring(0, separator).trim(), line.substring(separator + 1).trim());
                }
            }

            String planId = values.get(KEY_PLAN_ID);
            String savedAt = values.get(KEY_SAVED_AT);
            if (planId == null || savedAt == null) {
                return Optional.empty();
            }

            return Optional.of(new SelectedPlan(
                    planId,
                    values.getOrDefault(KEY_PLAN_NAME, planId),
                    values.getOrDefault(KEY_USER_NAME, ""),
                    LocalDateTime.parse(savedAt, TIMESTAMP)));
        } catch (IOException | DateTimeParseException e) {
            // 存档不可读或格式不对，按没有存档处理
            return Optional.empty();
        }
    }
}
