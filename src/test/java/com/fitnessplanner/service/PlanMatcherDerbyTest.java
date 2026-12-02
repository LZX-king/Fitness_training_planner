package com.fitnessplanner.service;

import com.fitnessplanner.model.UserProfile;
import com.fitnessplanner.model.enums.ExperienceLevel;
import com.fitnessplanner.model.enums.Gender;
import com.fitnessplanner.model.enums.SessionDuration;
import com.fitnessplanner.model.enums.TrainingGoal;
import com.fitnessplanner.repository.derby.DerbyPlanRepository;
import com.fitnessplanner.repository.file.CsvPlanRepository;
import org.junit.Test;

import java.nio.file.Files;

import static org.junit.Assert.*;

public class PlanMatcherDerbyTest {
    @Test
    public void filtersByLevelAndGoalThenRanksClosestScheduleFirst() throws Exception {
        var repository = new DerbyPlanRepository(Files.createTempDirectory("matcher-").resolve("db"));
        repository.importIfEmpty(new CsvPlanRepository());
        var profile = new UserProfile("Tester", Gender.MALE, 25, 170, 70,
                ExperienceLevel.BEGINNER, TrainingGoal.PHYSICAL_FITNESS, 3,
                SessionDuration.MIN_30);

        var matches = new PlanMatcher(repository).match(profile);

        assertEquals(3, matches.size());
        assertEquals("PF01", matches.get(0).getPlan().getId());
        assertTrue(matches.get(0).getScore() > matches.get(1).getScore());
        for (var match : matches) {
            assertEquals(ExperienceLevel.BEGINNER, match.getPlan().getLevel());
            assertEquals(TrainingGoal.PHYSICAL_FITNESS, match.getPlan().getGoal());
        }
    }
}
