package com.fitnessplanner.gui.screens;

import com.fitnessplanner.gui.AppContext;
import com.fitnessplanner.gui.ScreenNavigator;
import com.fitnessplanner.model.SelectedPlan;
import com.fitnessplanner.repository.derby.DerbyPlanRepository;
import com.fitnessplanner.repository.derby.DerbyPlanSelectionStore;
import com.fitnessplanner.repository.derby.DerbyTrainingSessionStore;
import com.fitnessplanner.repository.file.CsvPlanRepository;
import com.fitnessplanner.repository.file.FileProfileStore;
import org.junit.Test;

import javax.swing.JButton;
import javax.swing.JTable;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.SwingUtilities;
import java.awt.Component;
import java.awt.Container;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.List;

import static org.junit.Assert.*;

public class LogScreenEditingTest {
    @Test
    public void clickingSaveWhileSetCellIsBeingEditedPersistsTheTypedValueAndShowsFeedback()
            throws Exception {
        var directory = Files.createTempDirectory("log-screen-");
        var database = directory.resolve("db");
        var plans = new DerbyPlanRepository(database);
        plans.importIfEmpty(new CsvPlanRepository());
        var selection = new DerbyPlanSelectionStore(database);
        var sessions = new DerbyTrainingSessionStore(database);
        selection.save(SelectedPlan.now(plans.findById("PF01").orElseThrow(), "Tester"));
        var context = AppContext.of(plans, selection, sessions,
                new FileProfileStore(directory.resolve("profile.txt")),
                new com.fitnessplanner.repository.derby.DerbyUsedPlanStore(database));
        List<String> messages = new ArrayList<>();

        SwingUtilities.invokeAndWait(() -> {
            LogScreen screen = new LogScreen(context, new ScreenNavigator() {
                public void showScreen(Screen next) { }
            });
            screen.onShow();
            JTable table = find(screen, JTable.class);
            assertNotNull(table);
            assertTrue(table.editCellAt(0, 2));
            ((JTextField) table.getEditorComponent()).setText("12,10,8");
            JButton save = findButton(screen, "Save session");
            assertNotNull(save);
            save.doClick();
            messages.add(findFeedbackText(screen));
        });

        assertEquals(1, sessions.findAll().size());
        assertEquals(List.of(12, 10, 8), sessions.findAll().get(0).getResults().get(0)
                .getSets().stream().map(set -> set.getActualAmount()).toList());
        assertTrue(messages.get(0), messages.get(0).contains("First session recorded"));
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

    private static String findFeedbackText(Container root) {
        for (Component component : root.getComponents()) {
            if (component instanceof JTextArea area
                    && area.getText().contains("First session recorded")) {
                return area.getText();
            }
            if (component instanceof Container child) {
                String found = findFeedbackText(child);
                if (!found.isEmpty()) return found;
            }
        }
        return "";
    }
}
