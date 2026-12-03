package com.fitnessplanner.gui.screens;

import com.fitnessplanner.gui.AppContext;
import com.fitnessplanner.model.SelectedPlan;
import com.fitnessplanner.repository.derby.DerbyPlanRepository;
import com.fitnessplanner.repository.derby.DerbyPlanSelectionStore;
import com.fitnessplanner.repository.derby.DerbyTrainingSessionStore;
import com.fitnessplanner.repository.derby.DerbyUsedPlanStore;
import com.fitnessplanner.repository.file.CsvPlanRepository;
import com.fitnessplanner.repository.file.FileProfileStore;
import org.junit.Test;

import javax.swing.JPanel;
import javax.swing.JTextField;
import javax.swing.SwingUtilities;
import java.awt.Component;
import java.awt.Container;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

public class HomeChecklistPrefillTest {
    @Test
    public void homeMarksPrefillPlannedSetsWithoutSavingAndPreserveEdits() throws Exception {
        var directory = Files.createTempDirectory("home-prefill-");
        var database = directory.resolve("db");
        var plans = new DerbyPlanRepository(database);
        plans.importIfEmpty(new CsvPlanRepository());
        var plan = plans.findById("PF01").orElseThrow();
        var exercise = plan.getDays().get(0).getExercises().get(0);
        var selection = new DerbyPlanSelectionStore(database);
        selection.save(SelectedPlan.now(plan, "Tester"));
        var context = AppContext.of(plans, selection, new DerbyTrainingSessionStore(database),
                new FileProfileStore(directory.resolve("profile.txt")), new DerbyUsedPlanStore(database));
        SwingUtilities.invokeAndWait(() -> {
            var screen = new LogScreen(context, next -> { });
            screen.syncHomeChecklist(plan.getId(), 1, Set.of(exercise.getExerciseId()));
            screen.onShow();
            JPanel entryList = entryList(screen);
            List<JTextField> amounts = textFields((Container) entryList.getComponent(0));
            assertEquals(exercise.getSets(), amounts.size());
            for (JTextField amount : amounts) {
                assertEquals(String.valueOf(exercise.getAmount()), amount.getText());
            }
            assertTrue(context.getLogService().history().isEmpty());

            screen.syncHomeChecklist(plan.getId(), 1, Set.of());
            assertEquals("", textFields((Container) entryList.getComponent(0)).get(0).getText());
            screen.syncHomeChecklist(plan.getId(), 1, Set.of(exercise.getExerciseId()));

            textFields((Container) entryList.getComponent(0)).get(0).setText("17");
            screen.syncHomeChecklist(plan.getId(), 1, Set.of());
            assertEquals("17", textFields((Container) entryList.getComponent(0)).get(0).getText());
        });
    }

    private static JPanel entryList(LogScreen screen) {
        try {
            var field = LogScreen.class.getDeclaredField("entryList");
            field.setAccessible(true);
            return (JPanel) field.get(screen);
        } catch (ReflectiveOperationException e) { throw new AssertionError(e); }
    }

    private static List<JTextField> textFields(Container root) {
        List<JTextField> fields = new ArrayList<>();
        for (Component component : root.getComponents()) {
            if (component instanceof JTextField field) fields.add(field);
            else if (component instanceof Container child) fields.addAll(textFields(child));
        }
        return fields;
    }
}
