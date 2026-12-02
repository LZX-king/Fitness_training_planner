package com.fitnessplanner.service;

import com.fitnessplanner.exception.InvalidInputException;
import com.fitnessplanner.model.SelectedPlan;
import com.fitnessplanner.repository.derby.DerbyPlanRepository;
import com.fitnessplanner.repository.derby.DerbyPlanSelectionStore;
import com.fitnessplanner.repository.derby.DerbyTrainingSessionStore;
import com.fitnessplanner.repository.file.CsvPlanRepository;
import org.junit.Test;

import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;

import static org.junit.Assert.*;

public class TrainingLogServiceDerbyTest {
    @Test
    public void correctionUsesOriginalPlanAndPersistsSameSessionId() throws Exception {
        Path database = Files.createTempDirectory("service-derby-").resolve("db");
        var plans = new DerbyPlanRepository(database);
        plans.importIfEmpty(new CsvPlanRepository());
        var selections = new DerbyPlanSelectionStore(database);
        var sessions = new DerbyTrainingSessionStore(database);
        var service = new TrainingLogService(plans, selections, sessions);
        selections.save(SelectedPlan.now(plans.findById("PF01").orElseThrow(), "Tester"));
        var original = service.recordSession(LocalDate.now(), 1, Map.of(1, List.of(12, 10)));

        selections.save(SelectedPlan.now(plans.findById("BM01").orElseThrow(), "Tester"));
        var corrected = service.correctSession(original.getSessionId(), LocalDate.now(), 1,
                Map.of(1, List.of(8, 7, 6)));

        assertEquals(original.getSessionId(), corrected.getSessionId());
        assertEquals("PF01", corrected.getPlanId());
        assertEquals(1, new DerbyTrainingSessionStore(database).findAll().size());
        var saved = sessions.findById(original.getSessionId()).orElseThrow();
        assertEquals("PF01", saved.getPlanId());
        assertEquals(List.of(8, 7, 6), saved.getResults().get(0).getSets().stream()
                .map(set -> set.getActualAmount()).toList());
    }

    @Test
    public void invalidCorrectionLeavesStoredSessionUnchanged() throws Exception {
        Path database = Files.createTempDirectory("service-derby-").resolve("db");
        var plans = new DerbyPlanRepository(database);
        plans.importIfEmpty(new CsvPlanRepository());
        var selections = new DerbyPlanSelectionStore(database);
        var sessions = new DerbyTrainingSessionStore(database);
        var service = new TrainingLogService(plans, selections, sessions);
        selections.save(SelectedPlan.now(plans.findById("PF01").orElseThrow(), "Tester"));
        var original = service.recordSession(LocalDate.now(), 1, Map.of(1, List.of(12)));

        try {
            service.correctSession(original.getSessionId(), LocalDate.now(), 1,
                    Map.of(1, List.of(0)));
            fail("A zero actual amount must be rejected");
        } catch (InvalidInputException expected) {
            assertEquals(12, sessions.findById(original.getSessionId()).orElseThrow()
                    .getResults().get(0).getSets().get(0).getActualAmount());
        }
    }
}
