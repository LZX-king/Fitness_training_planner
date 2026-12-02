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

import javax.swing.JComboBox;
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

public class HistoryScreenNavigationTest {
    @Test
    public void filteringByPlanThenOpeningAnotherSessionRestoresAllAndSelectsIt() throws Exception {
        var directory = Files.createTempDirectory("history-navigation-");
        var database = directory.resolve("db");
        var plans = new DerbyPlanRepository(database);
        plans.importIfEmpty(new CsvPlanRepository());
        var selection = new DerbyPlanSelectionStore(database);
        var sessions = new DerbyTrainingSessionStore(database);
        var used = new DerbyUsedPlanStore(database);
        var log = new TrainingLogService(plans, selection, sessions);
        selection.save(SelectedPlan.now(plans.findById("PF01").orElseThrow(), "Tester"));
        var first = log.recordSession(LocalDate.now(), 1, Map.of(1, List.of(12)));
        selection.save(SelectedPlan.now(plans.findById("BM01").orElseThrow(), "Tester"));
        log.recordSession(LocalDate.now(), 1, Map.of(1, List.of(8)));
        var context = AppContext.of(plans, selection, sessions,
                new FileProfileStore(directory.resolve("profile.txt")), used);

        SwingUtilities.invokeAndWait(() -> {
            var screen = new HistoryScreen(context, new ScreenNavigator() {
                public void showScreen(Screen next) { }
            });
            screen.onShow();
            JTable table = find(screen, JTable.class);
            JComboBox<?> planFilter = find(screen, JComboBox.class);
            assertNotNull(table);
            assertNotNull(planFilter);
            assertEquals(2, table.getRowCount());
            planFilter.setSelectedIndex(1);
            assertEquals(1, table.getRowCount());
            screen.showSession(first.getSessionId());
            assertEquals(2, table.getRowCount());
            assertEquals(first.getDate(), table.getValueAt(table.getSelectedRow(), 0));
            assertEquals("Beginner Foundation 30", table.getValueAt(table.getSelectedRow(), 1));
        });
    }

    private static <T> T find(Container root, Class<T> type) {
        for (Component component : root.getComponents()) {
            if (type.isInstance(component)) return type.cast(component);
            if (component instanceof Container child) {
                T found = find(child, type);
                if (found != null) return found;
            }
        }
        return null;
    }
}
