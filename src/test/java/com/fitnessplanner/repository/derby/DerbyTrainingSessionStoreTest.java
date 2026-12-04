package com.fitnessplanner.repository.derby;

import com.fitnessplanner.exception.PlanDataException;
import com.fitnessplanner.model.ExerciseResult;
import com.fitnessplanner.model.ExerciseFeeling;
import com.fitnessplanner.model.SetResult;
import com.fitnessplanner.model.TrainingSession;
import org.junit.Test;

import java.nio.file.Files;
import java.sql.DriverManager;
import java.time.LocalDate;
import java.util.List;

import static org.junit.Assert.*;

public class DerbyTrainingSessionStoreTest {
    @Test
    public void readsOrderedSetsAndReplacesTheOriginalSession() throws Exception {
        var path = Files.createTempDirectory("training-derby-").resolve("db");
        var store = new DerbyTrainingSessionStore(path);
        assertTrue(store.findAll().isEmpty());
        var original = TrainingSession.create(LocalDate.of(2026, 12, 1), "PF01", 1, List.of(
                exercise("Z", "Squat", "reps", 12, 10), exercise("A", "Plank", "seconds", 20)));
        store.save(original);
        var reopened = new DerbyTrainingSessionStore(path);
        var saved = reopened.findById(original.getSessionId()).orElseThrow();
        assertEquals(List.of("Z", "A"), saved.getResults().stream().map(ExerciseResult::getExerciseId).toList());
        assertEquals(List.of(12, 10), saved.getResults().getFirst().getSets()
                .stream().map(SetResult::getActualAmount).toList());
        assertEquals("seconds", saved.getResults().getLast().getUnit());
        assertNull(saved.getResults().getFirst().getFeeling());

        reopened.save(new TrainingSession(original.getSessionId(), original.getDate(), "PF01", 1,
                List.of(exercise("Z", "Squat", "reps", 8))));
        assertEquals(1, store.findAll().size());
        var corrected = store.findById(original.getSessionId()).orElseThrow();
        assertEquals(1, corrected.getResults().size());
        assertEquals(1, corrected.getResults().getFirst().getSets().size());
        assertEquals(8, corrected.getResults().getFirst().getSets().getFirst().getActualAmount());
    }

    @Test
    public void feelingSurvivesReopenAndCorrection() throws Exception {
        var path = Files.createTempDirectory("training-feeling-").resolve("db");
        var store = new DerbyTrainingSessionStore(path);
        var first = new ExerciseResult("E1", "Squat", "reps", List.of(new SetResult(1, 12)),
                ExerciseFeeling.CHALLENGING);
        var session = TrainingSession.create(LocalDate.of(2026, 12, 1), "PF01", 1,
                List.of(first));
        store.save(session);
        assertEquals(ExerciseFeeling.CHALLENGING,
                new DerbyTrainingSessionStore(path).findById(session.getSessionId())
                        .orElseThrow().getResults().getFirst().getFeeling());
        var corrected = new TrainingSession(session.getSessionId(), session.getDate(), "PF01", 1,
                List.of(new ExerciseResult("E1", "Squat", "reps", List.of(new SetResult(1, 8)),
                        ExerciseFeeling.VERY_HARD)));
        store.save(corrected);
        assertEquals(ExerciseFeeling.VERY_HARD,
                new DerbyTrainingSessionStore(path).findById(session.getSessionId())
                        .orElseThrow().getResults().getFirst().getFeeling());
    }

    @Test
    public void anExistingDatabaseGetsTheOptionalFeelingTable() throws Exception {
        var path = Files.createTempDirectory("old-training-db-").resolve("db");
        try (var connection = DriverManager.getConnection("jdbc:derby:" + path + ";create=true");
             var statement = connection.createStatement()) {
            statement.executeUpdate("CREATE TABLE training_session (session_id VARCHAR(128) "
                    + "PRIMARY KEY, training_date DATE NOT NULL, plan_id VARCHAR(128) "
                    + "NOT NULL, day_number INTEGER NOT NULL)");
            statement.executeUpdate("CREATE TABLE training_set (session_id VARCHAR(128) "
                    + "NOT NULL REFERENCES training_session ON DELETE CASCADE, exercise_order "
                    + "INTEGER NOT NULL, exercise_id VARCHAR(128) NOT NULL, exercise_name "
                    + "VARCHAR(512) NOT NULL, unit VARCHAR(128) NOT NULL, set_number INTEGER "
                    + "NOT NULL, actual_amount INTEGER NOT NULL, PRIMARY KEY "
                    + "(session_id, exercise_order, set_number))");
        }
        var store = new DerbyTrainingSessionStore(path);
        var result = new ExerciseResult("E1", "Squat", "reps", List.of(new SetResult(1, 12)),
                ExerciseFeeling.EASY);
        var session = TrainingSession.create(LocalDate.of(2026, 12, 1), "PF01", 1,
                List.of(result));
        store.save(session);
        assertEquals(ExerciseFeeling.EASY,
                store.findById(session.getSessionId()).orElseThrow()
                        .getResults().getFirst().getFeeling());
    }

    @Test
    public void failedReplacementKeepsExistingSession() throws Exception {
        var store = new DerbyTrainingSessionStore(Files.createTempDirectory("training-rollback-").resolve("db"));
        var original = TrainingSession.create(LocalDate.of(2026, 12, 1), "PF01", 1,
                List.of(exercise("Z", "Squat", "reps", 12)));
        store.save(original);
        var invalid = new TrainingSession(original.getSessionId(), original.getDate(), "PF01", 2,
                List.of(exercise("Z", "X".repeat(513), "reps", 8)));
        assertThrows(PlanDataException.class, () -> store.save(invalid));
        var saved = store.findById(original.getSessionId()).orElseThrow();
        assertEquals(1, saved.getDayNumber());
        assertEquals(12, saved.getResults().getFirst().getSets().getFirst().getActualAmount());
    }

    private static ExerciseResult exercise(String id, String name, String unit, int... amounts) {
        var sets = java.util.stream.IntStream.range(0, amounts.length)
                .mapToObj(i -> new SetResult(i + 1, amounts[i])).toList();
        return new ExerciseResult(id, name, unit, sets);
    }
}
