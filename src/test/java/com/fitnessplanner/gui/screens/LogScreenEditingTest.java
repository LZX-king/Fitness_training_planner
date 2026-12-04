package com.fitnessplanner.gui.screens;

import com.fitnessplanner.gui.AppContext;
import com.fitnessplanner.gui.ScreenNavigator;
import com.fitnessplanner.model.SelectedPlan;
import com.fitnessplanner.model.ExerciseFeeling;
import com.fitnessplanner.repository.derby.DerbyPlanRepository;
import com.fitnessplanner.repository.derby.DerbyPlanSelectionStore;
import com.fitnessplanner.repository.derby.DerbyTrainingSessionStore;
import com.fitnessplanner.repository.file.CsvPlanRepository;
import com.fitnessplanner.repository.file.FileProfileStore;
import org.junit.Test;

import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JSpinner;
import javax.swing.JToggleButton;
import javax.swing.JPanel;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.SwingUtilities;
import java.awt.Component;
import java.awt.Container;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.List;
import java.util.Date;

import static org.junit.Assert.*;

public class LogScreenEditingTest {
    @Test
    public void enteringIndividualSetsAndSavingPersistsTheAmountsAndShowsFeedback()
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
            assertEquals(3, firstExerciseFields(screen).size());
            JButton addSet = findButton(screen, "+ Add set");
            assertNotNull(addSet);
            addSet.doClick();
            assertEquals(4, firstExerciseFields(screen).size());
            JButton removeSet = findButton(screen, "Remove last set");
            removeSet.doClick();
            assertEquals(3, firstExerciseFields(screen).size());
            List<JTextField> setFields = new ArrayList<>();
            collectSetFields(screen, setFields);
            assertTrue(setFields.size() >= 3);
            setFields.get(0).setText("12");
            setFields.get(1).setText("10");
            setFields.get(2).setText("8");
            JToggleButton feeling = findFeelingButton(screen, "Good challenge");
            assertNotNull(feeling);
            feeling.doClick();
            JComboBox<?> dayBox = find(screen, JComboBox.class);
            assertNotNull(dayBox);
            dayBox.setSelectedIndex(1);
            dayBox.setSelectedIndex(0);
            setFields.clear();
            collectSetFields(screen, setFields);
            assertEquals("12", setFields.get(0).getText());
            assertEquals("10", setFields.get(1).getText());
            assertEquals("8", setFields.get(2).getText());
            assertEquals(3, firstExerciseFields(screen).size());
            JButton save = findButton(screen, "Save session");
            assertNotNull(save);
            save.doClick();
            assertEquals(3, firstExerciseFields(screen).size());
            assertEquals("", firstExerciseFields(screen).get(0).getText());
            messages.add(findFeedbackText(screen));
            JButton viewSaved = findButton(screen, "View saved session");
            assertNotNull(viewSaved);
            assertTrue(viewSaved.isVisible());
            JSpinner dateSpinner = find(screen, JSpinner.class);
            assertNotNull(dateSpinner);
            Date current = (Date) dateSpinner.getValue();
            dateSpinner.setValue(new Date(current.getTime() - 86_400_000L));
            assertFalse(viewSaved.isVisible());
            assertFalse(findFeedbackText(screen).isEmpty());
            assertFalse(findFeedbackCard(screen).isVisible());
        });

        assertEquals(1, sessions.findAll().size());
        assertEquals(List.of(12, 10, 8), sessions.findAll().get(0).getResults().get(0)
                .getSets().stream().map(set -> set.getActualAmount()).toList());
        assertEquals(ExerciseFeeling.CHALLENGING,
                sessions.findAll().get(0).getResults().get(0).getFeeling());
        assertTrue(messages.get(0), messages.get(0).contains("First session recorded"));
    }

    private static void collectSetFields(Container root, List<JTextField> fields) {
        for (Component component : root.getComponents()) {
            if (component instanceof JTextField field && field.getColumns() == 7) fields.add(field);
            if (component instanceof Container child) collectSetFields(child, fields);
        }
    }

    private static List<JTextField> firstExerciseFields(LogScreen screen) {
        try {
            var field = LogScreen.class.getDeclaredField("entryList");
            field.setAccessible(true);
            JPanel list = (JPanel) field.get(screen);
            List<JTextField> fields = new ArrayList<>();
            collectSetFields((Container) list.getComponent(0), fields);
            return fields;
        } catch (ReflectiveOperationException e) {
            throw new AssertionError(e);
        }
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

    private static JToggleButton findFeelingButton(Container root, String text) {
        for (Component component : root.getComponents()) {
            if (component instanceof JToggleButton button && text.equals(button.getText())) return button;
            if (component instanceof Container child) {
                JToggleButton found = findFeelingButton(child, text);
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

    private static javax.swing.JPanel findFeedbackCard(Container root) {
        for (Component component : root.getComponents()) {
            if (component instanceof JTextArea area
                    && area.getText().contains("First session recorded")) {
                return (javax.swing.JPanel) area.getParent();
            }
            if (component instanceof Container child) {
                javax.swing.JPanel found = findFeedbackCard(child);
                if (found != null) return found;
            }
        }
        return null;
    }
}
