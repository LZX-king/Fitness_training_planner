package com.fitnessplanner.repository.derby;

import com.fitnessplanner.exception.PlanDataException;
import com.fitnessplanner.model.TrainingPlan;
import com.fitnessplanner.repository.PlanRepository;
import com.fitnessplanner.repository.file.CsvPlanRepository;
import org.junit.Test;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Optional;

import static org.junit.Assert.*;

public class DerbyPlanRepositoryTest {
    @Test
    public void importsWholeCsvCatalogAndReadsItAfterReopen() throws Exception {
        Path database = Files.createTempDirectory("presets-").resolve("db");
        var csv = new CsvPlanRepository();
        var repository = new DerbyPlanRepository(database);
        repository.importIfEmpty(csv);

        var reopened = new DerbyPlanRepository(database);
        List<TrainingPlan> actual = reopened.findAll();
        assertEquals(csv.findAll().size(), actual.size());
        for (int i = 0; i < actual.size(); i++) {
            TrainingPlan expected = csv.findAll().get(i);
            TrainingPlan plan = actual.get(i);
            assertEquals(expected.getId(), plan.getId());
            assertEquals(expected.getName(), plan.getName());
            assertEquals(expected.getLevel(), plan.getLevel());
            assertEquals(expected.getGoal(), plan.getGoal());
            assertEquals(expected.getDaysPerWeek(), plan.getDaysPerWeek());
            assertEquals(expected.getMinutes(), plan.getMinutes());
            assertEquals(expected.getSetting(), plan.getSetting());
            assertEquals(expected.getEquipment(), plan.getEquipment());
            assertEquals(expected.getSummary(), plan.getSummary());
            assertEquals(expected.getDays().size(), plan.getDays().size());
            assertEquals(expected.getExerciseCount(), plan.getExerciseCount());
            for (int day = 0; day < plan.getDays().size(); day++) {
                assertEquals(expected.getDays().get(day).getTheme(), plan.getDays().get(day).getTheme());
                for (int exercise = 0; exercise < plan.getDays().get(day).getExercises().size(); exercise++) {
                    var before = expected.getDays().get(day).getExercises().get(exercise);
                    var after = plan.getDays().get(day).getExercises().get(exercise);
                    assertEquals(before.getExerciseId(), after.getExerciseId());
                    assertEquals(before.getName(), after.getName());
                    assertEquals(before.getSets(), after.getSets());
                    assertEquals(before.getAmount(), after.getAmount());
                    assertEquals(before.getUnit(), after.getUnit());
                    assertEquals(before.getEquipment(), after.getEquipment());
                    assertEquals(before.getNote(), after.getNote());
                    assertEquals(before.isHighImpact(), after.isHighImpact());
                    assertEquals(before.getSourceId(), after.getSourceId());
                }
            }
        }
        assertTrue(reopened.findById(" pf01 ").isPresent());
        assertTrue(reopened.findById("missing").isEmpty());
    }

    @Test
    public void regularStartupDoesNotOverwriteButExplicitImportDoes() throws Exception {
        Path database = Files.createTempDirectory("presets-").resolve("db");
        var repository = new DerbyPlanRepository(database);
        TrainingPlan original = new CsvPlanRepository().findAll().get(0);
        TrainingPlan revised = new TrainingPlan(original.getId(), "Revised plan", original.getLevel(),
                original.getGoal(), original.getDaysPerWeek(), original.getMinutes(),
                original.getSetting(), original.getEquipment(), original.getSummary(), original.getDays());
        PlanRepository onePlan = new SinglePlanSource(revised);

        repository.importIfEmpty(new SinglePlanSource(original));
        repository.importIfEmpty(onePlan);
        assertEquals(original.getName(), repository.findById(original.getId()).orElseThrow().getName());

        repository.replaceFrom(onePlan);
        assertEquals("Revised plan", new DerbyPlanRepository(database)
                .findById(original.getId()).orElseThrow().getName());
    }

    @Test
    public void failedExplicitImportRollsBackOldCatalog() throws Exception {
        Path database = Files.createTempDirectory("presets-").resolve("db");
        var repository = new DerbyPlanRepository(database);
        TrainingPlan original = new CsvPlanRepository().findAll().get(0);
        repository.importIfEmpty(new SinglePlanSource(original));
        PlanRepository duplicateIds = new PlanRepository() {
            public List<TrainingPlan> findAll() { return List.of(original, original); }
            public Optional<TrainingPlan> findById(String id) { return Optional.of(original); }
        };

        try {
            repository.replaceFrom(duplicateIds);
            fail("Duplicate plan ID should reject replacement");
        } catch (PlanDataException expected) {
            assertEquals(1, new DerbyPlanRepository(database).findAll().size());
            assertEquals(original.getName(), repository.findById(original.getId()).orElseThrow().getName());
        }
    }

    private record SinglePlanSource(TrainingPlan plan) implements PlanRepository {
        public List<TrainingPlan> findAll() { return List.of(plan); }
        public Optional<TrainingPlan> findById(String id) {
            return plan.getId().equals(id) ? Optional.of(plan) : Optional.empty();
        }
    }
}
