package com.fitnessplanner.repository.file;

import com.fitnessplanner.exception.InvalidInputException;
import com.fitnessplanner.exception.PlanDataException;
import com.fitnessplanner.model.UserProfile;
import com.fitnessplanner.model.enums.ExperienceLevel;
import com.fitnessplanner.model.enums.Gender;
import com.fitnessplanner.model.enums.MenuOption;
import com.fitnessplanner.model.enums.SessionDuration;
import com.fitnessplanner.model.enums.TrainingGoal;
import com.fitnessplanner.repository.ProfileStore;

import java.io.IOException;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.NoSuchFileException;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * 把用户资料存成本地文本文件，默认 data/profile.txt。
 * <p>
 * 一行一个 key=value，枚举存 code 而不是 label，文案调整不影响旧存档：
 * <pre>
 * name=Alex
 * gender=M
 * age=25
 * height_cm=170
 * weight_kg=70.0
 * experience_level=B
 * goal=PF
 * days_per_week=3
 * session_duration=30
 * </pre>
 * 保存与选定计划一致：先写临时文件，再原子替换，失败时原存档保持不变。
 */
public class FileProfileStore implements ProfileStore {

    /** 默认存档位置，相对于程序的工作目录。该目录已在 .gitignore 中。 */
    public static final String DEFAULT_PATH = "data/profile.txt";

    private static final String KEY_NAME = "name";
    private static final String KEY_GENDER = "gender";
    private static final String KEY_AGE = "age";
    private static final String KEY_HEIGHT = "height_cm";
    private static final String KEY_WEIGHT = "weight_kg";
    private static final String KEY_LEVEL = "experience_level";
    private static final String KEY_GOAL = "goal";
    private static final String KEY_DAYS = "days_per_week";
    private static final String KEY_DURATION = "session_duration";

    private final Path file;

    public FileProfileStore() {
        this(Paths.get(DEFAULT_PATH));
    }

    /** 允许指定存档路径，便于测试。 */
    public FileProfileStore(Path file) {
        this.file = file;
    }

    public Path getFile() {
        return file;
    }

    @Override
    public void save(UserProfile profile) {
        StringBuilder content = new StringBuilder();
        content.append(KEY_NAME).append('=').append(profile.getName()).append(System.lineSeparator());
        content.append(KEY_GENDER).append('=').append(profile.getGender().getCode())
                .append(System.lineSeparator());
        content.append(KEY_AGE).append('=').append(profile.getAge()).append(System.lineSeparator());
        content.append(KEY_HEIGHT).append('=').append(profile.getHeightCm())
                .append(System.lineSeparator());
        content.append(KEY_WEIGHT).append('=').append(profile.getWeightKg())
                .append(System.lineSeparator());
        content.append(KEY_LEVEL).append('=').append(profile.getExperienceLevel().getCode())
                .append(System.lineSeparator());
        content.append(KEY_GOAL).append('=').append(profile.getGoal().getCode())
                .append(System.lineSeparator());
        content.append(KEY_DAYS).append('=').append(profile.getDaysPerWeek())
                .append(System.lineSeparator());
        content.append(KEY_DURATION).append('=').append(profile.getSessionDuration().getCode())
                .append(System.lineSeparator());

        Path temp = null;
        Path parent = file.getParent();
        Path directory = parent != null ? parent : Paths.get(".");
        try {
            if (parent != null) {
                Files.createDirectories(parent);
            }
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
            throw new PlanDataException("Could not save your profile to " + file
                    + ": this filesystem does not support an atomic replace, so the saved file was left unchanged.", e);
        } catch (IOException e) {
            throw new PlanDataException("Could not save your profile to " + file + ".", e);
        } finally {
            deleteTempQuietly(temp);
        }
    }

    @Override
    public Optional<UserProfile> load() {
        List<String> lines;
        try {
            lines = Files.readAllLines(file, StandardCharsets.UTF_8);
        } catch (NoSuchFileException e) {
            return Optional.empty();
        } catch (IOException | SecurityException e) {
            throw new PlanDataException("Could not read your saved profile from " + file + ".", e);
        }

        Map<String, String> values = new HashMap<>();
        for (String line : lines) {
            int separator = line.indexOf('=');
            if (separator > 0) {
                values.put(line.substring(0, separator).trim(), line.substring(separator + 1).trim());
            }
        }

        try {
            return Optional.of(new UserProfile(
                    require(values, KEY_NAME),
                    fromCode(Gender.values(), require(values, KEY_GENDER), KEY_GENDER),
                    parseInt(values, KEY_AGE),
                    parseInt(values, KEY_HEIGHT),
                    parseDouble(values, KEY_WEIGHT),
                    fromCode(ExperienceLevel.values(), require(values, KEY_LEVEL), KEY_LEVEL),
                    fromCode(TrainingGoal.values(), require(values, KEY_GOAL), KEY_GOAL),
                    parseInt(values, KEY_DAYS),
                    fromCode(SessionDuration.values(), require(values, KEY_DURATION), KEY_DURATION)));
        } catch (InvalidInputException | NumberFormatException e) {
            throw new PlanDataException("Saved profile in " + file + " is not valid: "
                    + e.getMessage() + ".", e);
        }
    }

    private static String require(Map<String, String> values, String key) {
        String value = values.get(key);
        if (value == null || value.isBlank()) {
            throw new PlanDataException("Saved profile is missing " + key + ".");
        }
        return value;
    }

    private static int parseInt(Map<String, String> values, String key) {
        return Integer.parseInt(require(values, key));
    }

    private static double parseDouble(Map<String, String> values, String key) {
        return Double.parseDouble(require(values, key));
    }

    private static <E extends Enum<E> & MenuOption> E fromCode(E[] values, String code, String key) {
        for (E value : values) {
            if (value.getCode().equalsIgnoreCase(code)) {
                return value;
            }
        }
        throw new PlanDataException("Saved profile has an unknown " + key + " value: " + code + ".");
    }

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
}
