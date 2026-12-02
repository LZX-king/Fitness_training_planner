package com.fitnessplanner.repository.derby;

import com.fitnessplanner.model.SelectedPlan;
import org.junit.Test;

import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDateTime;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

public class DerbyPlanSelectionStoreTest {
    @Test
    public void savesAndReplacesSelectionAcrossStoreInstances() throws Exception {
        Path database = Files.createTempDirectory("planner-derby-").resolve("db");
        var store = new DerbyPlanSelectionStore(database);
        assertTrue(store.load().isEmpty());
        var time = LocalDateTime.of(2026, 12, 2, 12, 30);
        store.save(new SelectedPlan("PF01", "Foundation", "Test user", time));

        var reopened = new DerbyPlanSelectionStore(database);
        var saved = reopened.load().orElseThrow();
        assertEquals("PF01", saved.getPlanId());
        assertEquals("Foundation", saved.getPlanName());
        assertEquals("Test user", saved.getUserName());
        assertEquals(time, saved.getSavedAt());

        reopened.save(new SelectedPlan("PF02", "Next plan", "Test user", time.plusMinutes(1)));
        assertEquals("PF02", store.load().orElseThrow().getPlanId());
    }
}
