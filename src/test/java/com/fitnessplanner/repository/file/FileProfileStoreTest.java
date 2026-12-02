package com.fitnessplanner.repository.file;

import com.fitnessplanner.exception.PlanDataException;
import com.fitnessplanner.model.UserProfile;
import com.fitnessplanner.model.enums.ExperienceLevel;
import com.fitnessplanner.model.enums.Gender;
import com.fitnessplanner.model.enums.SessionDuration;
import com.fitnessplanner.model.enums.TrainingGoal;
import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertThrows;
import static org.junit.Assert.assertTrue;

/** FileProfileStore 的保存、读取与损坏存档处理。 */
public class FileProfileStoreTest {

    @Rule
    public final TemporaryFolder folder = new TemporaryFolder();

    @Test
    public void savesAndLoadsProfile() throws Exception {
        Path file = folder.newFile("profile.txt").toPath();
        FileProfileStore store = new FileProfileStore(file);

        UserProfile profile = new UserProfile("Alex", Gender.FEMALE, 28, 165, 58.5,
                ExperienceLevel.INTERMEDIATE, TrainingGoal.LOSE_FAT, 4, SessionDuration.MIN_45);
        store.save(profile);

        UserProfile loaded = store.load().orElseThrow();
        assertEquals(profile.toSummary(), loaded.toSummary());
    }

    @Test
    public void missingFileMeansNoSavedProfile() {
        Path file = folder.getRoot().toPath().resolve("missing.txt");
        assertTrue(new FileProfileStore(file).load().isEmpty());
    }

    @Test
    public void incompleteFileReportsError() throws Exception {
        Path file = folder.newFile("broken.txt").toPath();
        Files.writeString(file, "name=Alex\n", StandardCharsets.UTF_8);

        assertThrows(PlanDataException.class, () -> new FileProfileStore(file).load());
    }

    @Test
    public void unknownLevelCodeReportsError() throws Exception {
        Path file = folder.newFile("unknown.txt").toPath();
        Files.writeString(file, String.join("\n",
                "name=Alex",
                "gender=M",
                "age=25",
                "height_cm=170",
                "weight_kg=70.0",
                "experience_level=ZZ",
                "goal=PF",
                "days_per_week=3",
                "session_duration=30"), StandardCharsets.UTF_8);

        assertThrows(PlanDataException.class, () -> new FileProfileStore(file).load());
    }
}
