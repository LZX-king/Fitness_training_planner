package com.fitnessplanner.gui.screens;

import com.fitnessplanner.gui.AppContext;
import com.fitnessplanner.gui.ScreenNavigator;
import com.fitnessplanner.model.SelectedPlan;
import com.fitnessplanner.repository.derby.DerbyPlanRepository;
import com.fitnessplanner.repository.derby.DerbyPlanSelectionStore;
import com.fitnessplanner.repository.derby.DerbyTrainingSessionStore;
import com.fitnessplanner.repository.derby.DerbyUsedPlanStore;
import com.fitnessplanner.repository.file.CsvPlanRepository;
import com.fitnessplanner.repository.file.FileProfileStore;
import com.fitnessplanner.service.TrainingLogService;
import org.junit.Test;

import javax.swing.JButton;
import javax.swing.JTable;
import javax.swing.SwingUtilities;
import java.awt.Component;
import java.awt.Container;
import java.nio.file.Files;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

public class PlanScreenUsedPlansTest {
    @Test
    public void previousPlansAreVisibleAndSwitchingBackPreservesHistoryRows() throws Exception {
        var directory = Files.createTempDirectory("plan-screen-used-");
        var database = directory.resolve("db");
        var plans = new DerbyPlanRepository(database);
        plans.importIfEmpty(new CsvPlanRepository());
        var selection = new DerbyPlanSelectionStore(database);
        var sessions = new DerbyTrainingSessionStore(database);
        var used = new DerbyUsedPlanStore(database);
        selection.save(SelectedPlan.now(plans.findById("PF01").orElseThrow(), "Tester"));
        new TrainingLogService(plans, selection, sessions)
                .recordSession(LocalDate.now(), 1, Map.of(1, List.of(12)));
        selection.save(SelectedPlan.now(plans.findById("BM01").orElseThrow(), "Tester"));
        var context = AppContext.of(plans, selection, sessions,
                new FileProfileStore(directory.resolve("profile.txt")), used);

        SwingUtilities.invokeAndWait(() -> {
            var screen = new PlanScreen(context, new ScreenNavigator() {
                public void showScreen(Screen next) { }
            });
            screen.onShow();
            JTable usedTable = findUsedTable(screen);
            assertNotNull(usedTable);
            assertEquals(2, usedTable.getRowCount());
            int oldRow = -1;
            for (int i = 0; i < usedTable.getRowCount(); i++) {
                if (usedTable.getValueAt(i, 0).toString().contains("Beginner Foundation")) oldRow = i;
            }
            assertTrue(oldRow >= 0);
            usedTable.setRowSelectionInterval(oldRow, oldRow);
            JButton switchButton = findButton(screen, "Switch to selected plan");
            assertNotNull(switchButton);
            assertTrue(switchButton.isEnabled());
            switchButton.doClick();
        });
        assertEquals("PF01", selection.load().orElseThrow().getPlanId());
        assertEquals(2, used.findAll().size());
        assertEquals(1, sessions.findAll().size());
    }

    private static JTable findUsedTable(Container root) {
        for (Component component : root.getComponents()) {
            if (component instanceof JTable table && table.getColumnCount() == 4) return table;
            if (component instanceof Container child) {
                JTable found = findUsedTable(child);
                if (found != null) return found;
            }
        }
        return null;
    }

    private static JButton findButton(Container root, String text) {
        for (Component component : root.getComponents()) {
            if (component instanceof JButton button && text.equals(button.getText())) return button;
            if (component instanceof Container child) {
                JButton found = findButton(child, text);
                if (found != null) return found;
            }
        }
        return null;
    }
}
