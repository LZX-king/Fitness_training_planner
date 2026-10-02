package com.fitnessplanner.repository.file;

import com.fitnessplanner.exception.PlanDataException;
import com.fitnessplanner.exception.InvalidInputException;
import com.fitnessplanner.model.ExerciseResult;
import com.fitnessplanner.model.SetResult;
import com.fitnessplanner.model.TrainingSession;
import com.fitnessplanner.repository.TrainingSessionStore;

import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.Properties;
import java.util.UUID;
import java.util.stream.Stream;

/** Saves each training session in a separate UTF-8 properties file. */
public final class FileTrainingSessionStore implements TrainingSessionStore {
    public static final String DEFAULT_DIRECTORY = "data/training-sessions";

    private final Path directory;

    public FileTrainingSessionStore() {
        this(Paths.get(DEFAULT_DIRECTORY));
    }

    public FileTrainingSessionStore(Path directory) {
        this.directory = directory;
    }

    @Override
    public void save(TrainingSession session) {
        if (session == null) {
            throw new IllegalArgumentException("Session must not be null.");
        }
        Path file = fileFor(session.getSessionId());
        Properties values = new Properties();
        values.setProperty("session.id", session.getSessionId());
        values.setProperty("date", session.getDate().toString());
        values.setProperty("plan.id", session.getPlanId());
        values.setProperty("day.number", Integer.toString(session.getDayNumber()));
        values.setProperty("results.count", Integer.toString(session.getResults().size()));

        for (int i = 0; i < session.getResults().size(); i++) {
            ExerciseResult result = session.getResults().get(i);
            String prefix = "result." + i + ".";
            values.setProperty(prefix + "id", result.getExerciseId());
            values.setProperty(prefix + "name", result.getExerciseName());
            values.setProperty(prefix + "unit", result.getUnit());
            values.setProperty(prefix + "sets.count", Integer.toString(result.getSets().size()));
            for (int j = 0; j < result.getSets().size(); j++) {
                values.setProperty(prefix + "set." + j + ".amount",
                        Integer.toString(result.getSets().get(j).getActualAmount()));
            }
        }

        try {
            Files.createDirectories(directory);
            try (Writer writer = Files.newBufferedWriter(file, StandardCharsets.UTF_8)) {
                values.store(writer, "Fitness Training Planner session");
            }
        } catch (IOException e) {
            throw new PlanDataException("Could not save training session to " + file + ".", e);
        }
    }

    @Override
    public List<TrainingSession> findAll() {
        if (!Files.exists(directory)) {
            return List.of();
        }
        List<TrainingSession> sessions = new ArrayList<>();
        try (Stream<Path> files = Files.list(directory)) {
            for (Path file : files.filter(path -> path.getFileName().toString().endsWith(".properties"))
                    .toList()) {
                sessions.add(read(file));
            }
        } catch (IOException e) {
            throw new PlanDataException("Could not read training sessions from " + directory + ".", e);
        }
        sessions.sort(Comparator.comparing(TrainingSession::getDate)
                .thenComparing(TrainingSession::getSessionId));
        return List.copyOf(sessions);
    }

    @Override
    public Optional<TrainingSession> findById(String sessionId) {
        Path file = fileFor(sessionId);
        return Files.exists(file) ? Optional.of(read(file)) : Optional.empty();
    }

    private Path fileFor(String sessionId) {
        try {
            UUID.fromString(sessionId);
        } catch (IllegalArgumentException | NullPointerException e) {
            throw new IllegalArgumentException("Session ID must be a UUID.", e);
        }
        return directory.resolve(sessionId + ".properties");
    }

    private TrainingSession read(Path file) {
        Properties values = new Properties();
        try (Reader reader = Files.newBufferedReader(file, StandardCharsets.UTF_8)) {
            values.load(reader);
            String id = required(values, "session.id");
            if (!file.equals(fileFor(id))) {
                throw new IllegalArgumentException("Session ID differs from file name.");
            }
            LocalDate date = LocalDate.parse(required(values, "date"));
            String planId = required(values, "plan.id");
            int dayNumber = positive(values, "day.number");
            int resultCount = positive(values, "results.count");
            List<ExerciseResult> results = new ArrayList<>();
            for (int i = 0; i < resultCount; i++) {
                String prefix = "result." + i + ".";
                int setCount = positive(values, prefix + "sets.count");
                List<SetResult> sets = new ArrayList<>();
                for (int j = 0; j < setCount; j++) {
                    sets.add(new SetResult(j + 1, positive(values, prefix + "set." + j + ".amount")));
                }
                results.add(new ExerciseResult(required(values, prefix + "id"),
                        required(values, prefix + "name"), required(values, prefix + "unit"), sets));
            }
            return new TrainingSession(id, date, planId, dayNumber, results);
        } catch (IOException | IllegalArgumentException | DateTimeParseException | InvalidInputException e) {
            throw new PlanDataException("Training session file is unreadable or invalid: " + file + ".", e);
        }
    }

    private static String required(Properties values, String key) {
        String value = values.getProperty(key);
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException("Missing value: " + key);
        }
        return value;
    }

    private static int positive(Properties values, String key) {
        int number = Integer.parseInt(required(values, key));
        if (number < 1) {
            throw new IllegalArgumentException("Value must be positive: " + key);
        }
        return number;
    }
}
