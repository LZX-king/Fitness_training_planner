package com.fitnessplanner.gui.screens;

import com.fitnessplanner.gui.AppContext;
import com.fitnessplanner.gui.ScreenNavigator;
import com.fitnessplanner.model.SelectedPlan;
import com.fitnessplanner.model.UserProfile;
import com.fitnessplanner.model.enums.ExperienceLevel;
import com.fitnessplanner.model.enums.Gender;
import com.fitnessplanner.model.enums.SessionDuration;
import com.fitnessplanner.model.enums.TrainingGoal;
import com.fitnessplanner.repository.derby.DerbyPlanRepository;
import com.fitnessplanner.repository.derby.DerbyPlanSelectionStore;
import com.fitnessplanner.repository.derby.DerbyTrainingSessionStore;
import com.fitnessplanner.repository.derby.DerbyUsedPlanStore;
import com.fitnessplanner.repository.file.CsvPlanRepository;
import com.fitnessplanner.repository.file.FileProfileStore;
import com.fitnessplanner.service.TrainingLogService;
import org.junit.Test;

import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.SwingUtilities;
import java.awt.Component;
import java.awt.Container;
import java.nio.file.Files;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

public class PlanScreenUsedPlansTest {
    @Test
    public void searchRequiresProfileAndShowsMatchesOnlyAfterClick() throws Exception {
        var directory = Files.createTempDirectory("plan-screen-search-");
        var database = directory.resolve("db");
        var plans = new DerbyPlanRepository(database);
        plans.importIfEmpty(new CsvPlanRepository());
        var profileStore = new FileProfileStore(directory.resolve("profile.txt"));
        var context = AppContext.of(plans, new DerbyPlanSelectionStore(database),
                new DerbyTrainingSessionStore(database), profileStore,
                new DerbyUsedPlanStore(database));
        PlanScreen[] screen = new PlanScreen[1];
        SwingUtilities.invokeAndWait(() -> {
            screen[0] = new PlanScreen(context, next -> { });
            screen[0].onShow();
            assertFalse(resultsPanel(screen[0]).isVisible());
            findButton(screen[0], "Search").doClick();
            assertFalse(resultsPanel(screen[0]).isVisible());
        });
        profileStore.save(new UserProfile("Tester", Gender.PREFER_NOT_TO_SAY, 25, 170,
                70, ExperienceLevel.BEGINNER, TrainingGoal.PHYSICAL_FITNESS, 3,
                SessionDuration.MIN_30));
        SwingUtilities.invokeAndWait(() -> {
            screen[0].onShow();
            assertFalse(resultsPanel(screen[0]).isVisible());
            findButton(screen[0], "Search").doClick();
            assertTrue("Search did not show results: " + message(screen[0]),
                    resultsPanel(screen[0]).isVisible());
            assertTrue(matchCards(screen[0]).getComponentCount() > 0);
            ((JButton) matchCards(screen[0]).getComponent(0)).doClick();
            assertTrue(hasLabel(screen[0], "Previewing: PF"));
        });
    }

    private static JPanel resultsPanel(PlanScreen screen) {
        try {
            var field = PlanScreen.class.getDeclaredField("searchResultsPanel");
            field.setAccessible(true);
            return (JPanel) field.get(screen);
        } catch (ReflectiveOperationException e) { throw new AssertionError(e); }
    }

    private static String message(PlanScreen screen) {
        try {
            var field = PlanScreen.class.getDeclaredField("message");
            field.setAccessible(true);
            return ((javax.swing.JTextArea) field.get(screen)).getText();
        } catch (ReflectiveOperationException e) { throw new AssertionError(e); }
    }

    private static JPanel matchCards(PlanScreen screen) {
        try {
            var field = PlanScreen.class.getDeclaredField("matchCards");
            field.setAccessible(true);
            return (JPanel) field.get(screen);
        } catch (ReflectiveOperationException e) { throw new AssertionError(e); }
    }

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
            assertTrue(hasLabel(screen, "Beginner Foundation"));
            assertTrue(hasLabel(screen, "Currently using:"));
            JButton switchButton = findButton(screen, "Switch to this plan");
            assertNotNull(switchButton);
            assertTrue(switchButton.isEnabled());
            switchButton.doClick();
        });
        assertEquals("PF01", selection.load().orElseThrow().getPlanId());
        assertEquals(2, used.findAll().size());
        assertEquals(1, sessions.findAll().size());
    }

    private static boolean hasLabel(Container root, String text) {
        for (Component component : root.getComponents()) {
            if (component instanceof JLabel label && label.getText().contains(text)) return true;
            if (component instanceof Container child) {
                if (hasLabel(child, text)) return true;
            }
        }
        return false;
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
