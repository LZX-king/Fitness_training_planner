package com.fitnessplanner.repository.file;

import com.fitnessplanner.model.ExerciseFeeling;
import com.fitnessplanner.model.ExerciseResult;
import com.fitnessplanner.model.SetResult;
import com.fitnessplanner.model.TrainingSession;
import org.junit.Test;

import java.nio.file.Files;
import java.time.LocalDate;
import java.util.List;

import static org.junit.Assert.assertEquals;

public class FileTrainingSessionFeelingTest {
    @Test public void feelingSurvivesFileRoundTrip() throws Exception {
        var directory = Files.createTempDirectory("file-feeling-");
        var store = new FileTrainingSessionStore(directory);
        var result = new ExerciseResult("E1", "Squat", "reps", List.of(new SetResult(1, 12)),
                ExerciseFeeling.EASY);
        var session = TrainingSession.create(LocalDate.of(2026, 12, 1), "PF01", 1,
                List.of(result));
        store.save(session);
        assertEquals(ExerciseFeeling.EASY,
                new FileTrainingSessionStore(directory).findById(session.getSessionId())
                        .orElseThrow().getResults().getFirst().getFeeling());
    }
}
