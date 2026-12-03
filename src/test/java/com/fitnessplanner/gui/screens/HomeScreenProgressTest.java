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

import javax.swing.JLabel;
import javax.swing.SwingUtilities;
import java.awt.Component;
import java.awt.Container;
import java.nio.file.Files;
import java.time.LocalDate;
import java.util.Map;
import java.util.List;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.Assert.assertTrue;

public class HomeScreenProgressTest {
    @Test
    public void todayChecklistCountsExercisesForCurrentPlanOnly() throws Exception {
        var directory = Files.createTempDirectory("home-progress-");
        var database = directory.resolve("db");
        var plans = new DerbyPlanRepository(database);
        plans.importIfEmpty(new CsvPlanRepository());
        var selections = new DerbyPlanSelectionStore(database);
        var sessions = new DerbyTrainingSessionStore(database);
        var context = AppContext.of(plans, selections, sessions,
                new FileProfileStore(directory.resolve("profile.txt")),
                new com.fitnessplanner.repository.derby.DerbyUsedPlanStore(database));
        var pf01 = plans.findById("PF01").orElseThrow();
        selections.save(SelectedPlan.now(pf01, "Tester"));
        context.getLogService().recordSession(LocalDate.now(), 1, Map.of(1, List.of(12)));
        context.getLogService().recordSession(LocalDate.now(), 1, Map.of(1, List.of(10)));
        AtomicReference<String> label = new AtomicReference<>();
        AtomicReference<String> weekly = new AtomicReference<>();

        SwingUtilities.invokeAndWait(() -> {
            HomeScreen screen = new HomeScreen(context, new ScreenNavigator() {
                public void showScreen(Screen next) { }
            });
            screen.onShow();
            label.set(findChecklistLabel(screen));
            weekly.set(findWeeklyLabel(screen));
        });
        assertTrue(label.get(), label.get().contains("1 / " + pf01.getDays().get(0).getExercises().size()
                + " exercises checked today"));
        assertTrue(weekly.get(), weekly.get().contains("1 / 3 training days for current plan"));

        selections.save(SelectedPlan.now(plans.findById("PF02").orElseThrow(), "Tester"));
        SwingUtilities.invokeAndWait(() -> {
            HomeScreen screen = new HomeScreen(context, new ScreenNavigator() {
                public void showScreen(Screen next) { }
            });
            screen.onShow();
            label.set(findChecklistLabel(screen));
            weekly.set(findWeeklyLabel(screen));
        });
        assertTrue(label.get(), label.get().startsWith("0 / "));
        assertTrue(weekly.get(), weekly.get().contains("0 / 3 training days for current plan"));
    }

    private static String findChecklistLabel(Container root) {
        for (Component component : root.getComponents()) {
            if (component instanceof JLabel label && label.getText().contains("exercises checked today")) {
                return label.getText();
            }
            if (component instanceof Container child) {
                String found = findChecklistLabel(child);
                if (found != null) return found;
            }
        }
        return null;
    }

    private static String findWeeklyLabel(Container root) {
        for (Component component : root.getComponents()) {
            if (component instanceof JLabel label && label.getText().startsWith("This week")) {
                return label.getText();
            }
            if (component instanceof Container child) {
                String found = findWeeklyLabel(child);
                if (found != null) return found;
            }
        }
        return null;
    }
}
