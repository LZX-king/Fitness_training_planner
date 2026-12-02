package com.fitnessplanner.repository.derby;

import com.fitnessplanner.model.SelectedPlan;
import com.fitnessplanner.repository.file.CsvPlanRepository;
import com.fitnessplanner.service.TrainingLogService;
import org.junit.Test;

import java.nio.file.Files;
import java.sql.DriverManager;
import java.sql.Statement;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;
import static org.junit.Assert.assertThrows;

public class DerbyUsedPlanStoreTest {
    @Test
    public void switchingFromAtoBAndBackKeepsEachPlansCumulativeSessions() throws Exception {
        var database = Files.createTempDirectory("used-plans-").resolve("db");
        var plans = new DerbyPlanRepository(database);
        plans.importIfEmpty(new CsvPlanRepository());
        var selection = new DerbyPlanSelectionStore(database);
        var sessions = new DerbyTrainingSessionStore(database);
        var used = new DerbyUsedPlanStore(database);
        var service = new TrainingLogService(plans, selection, sessions);

        selection.save(SelectedPlan.now(plans.findById("PF01").orElseThrow(), "Tester"));
        service.recordSession(LocalDate.now(), 1, Map.of(1, List.of(12)));
        selection.save(SelectedPlan.now(plans.findById("BM01").orElseThrow(), "Tester"));
        service.recordSession(LocalDate.now(), 1, Map.of(1, List.of(8)));
        selection.save(SelectedPlan.now(plans.findById("PF01").orElseThrow(), "Tester"));
        service.recordSession(LocalDate.now(), 1, Map.of(1, List.of(10)));

        assertEquals("PF01", new DerbyPlanSelectionStore(database).load().orElseThrow().getPlanId());
        var reopened = new DerbyUsedPlanStore(database).findAll();
        assertEquals(2, reopened.size());
        assertEquals(2, reopened.stream().filter(plan -> plan.planId().equals("PF01"))
                .findFirst().orElseThrow().sessionCount());
        assertEquals(1, reopened.stream().filter(plan -> plan.planId().equals("BM01"))
                .findFirst().orElseThrow().sessionCount());
        assertEquals(3, sessions.findAll().size());
        assertTrue(used.findAll().stream().allMatch(plan -> plan.lastTrainedOn() != null));
    }

    @Test
    public void selectionWithoutTrainingStillAppearsInUsedPlans() throws Exception {
        var database = Files.createTempDirectory("used-plans-").resolve("db");
        var selection = new DerbyPlanSelectionStore(database);
        new DerbyTrainingSessionStore(database);
        selection.save(new SelectedPlan("PF01", "First", "Tester",
                java.time.LocalDateTime.of(2026, 12, 1, 10, 0)));

        var used = new DerbyUsedPlanStore(database).findAll();
        assertEquals(1, used.size());
        assertEquals(0, used.get(0).sessionCount());
        assertEquals("PF01", used.get(0).planId());
    }

    @Test
    public void olderDatabaseBackfillsSelectionAndRecordedPlanOnlyOnce() throws Exception {
        var database = Files.createTempDirectory("legacy-plans-").resolve("db");
        String url = "jdbc:derby:" + database.toAbsolutePath();
        try (var connection = DriverManager.getConnection(url + ";create=true");
             Statement statement = connection.createStatement()) {
            statement.executeUpdate("""
                    CREATE TABLE selected_plan (
                        slot INTEGER PRIMARY KEY, plan_id VARCHAR(128) NOT NULL,
                        plan_name VARCHAR(512) NOT NULL, user_name VARCHAR(512),
                        saved_at TIMESTAMP NOT NULL)
                    """);
            statement.executeUpdate("""
                    INSERT INTO selected_plan VALUES
                    (1, 'PF01', 'Original plan', 'Tester', TIMESTAMP('2026-12-01 10:00:00'))
                    """);
        }
        var sessions = new DerbyTrainingSessionStore(database);
        sessions.save(new com.fitnessplanner.model.TrainingSession(
                "legacy-session", LocalDate.of(2026, 11, 30), "BM01", 1,
                List.of(new com.fitnessplanner.model.ExerciseResult(
                        "BM01-D1-E1", "Exercise", "reps",
                        List.of(new com.fitnessplanner.model.SetResult(1, 8))))));

        var used = new DerbyUsedPlanStore(database).findAll();
        assertEquals(2, used.size());
        assertEquals(2, new DerbyUsedPlanStore(database).findAll().size());
        assertEquals(0, used.stream().filter(plan -> plan.planId().equals("PF01"))
                .findFirst().orElseThrow().sessionCount());
        assertEquals(1, used.stream().filter(plan -> plan.planId().equals("BM01"))
                .findFirst().orElseThrow().sessionCount());
    }

    @Test
    public void ratingPersistsAcrossReopenAndCannotCreateAnUnusedPlan() throws Exception {
        var database = Files.createTempDirectory("rated-plans-").resolve("db");
        var selection = new DerbyPlanSelectionStore(database);
        new DerbyTrainingSessionStore(database);
        selection.save(new SelectedPlan("PF01", "First", "Tester",
                java.time.LocalDateTime.of(2026, 12, 1, 10, 0)));
        var used = new DerbyUsedPlanStore(database);
        used.rate("PF01", 5);
        assertEquals(Integer.valueOf(5), new DerbyUsedPlanStore(database).findAll().get(0).rating());
        used.rate("PF01", 0);
        assertEquals(Integer.valueOf(0), new DerbyUsedPlanStore(database).findAll().get(0).rating());
        assertThrows(IllegalArgumentException.class, () -> used.rate("PF01", 6));
        assertThrows(IllegalArgumentException.class, () -> used.rate("BM01", 3));
        assertEquals(1, used.findAll().size());
    }
}
