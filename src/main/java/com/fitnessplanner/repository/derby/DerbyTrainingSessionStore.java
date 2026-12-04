package com.fitnessplanner.repository.derby;

import com.fitnessplanner.exception.PlanDataException;
import com.fitnessplanner.model.ExerciseResult;
import com.fitnessplanner.model.ExerciseFeeling;
import com.fitnessplanner.model.SetResult;
import com.fitnessplanner.model.TrainingSession;
import com.fitnessplanner.repository.TrainingSessionStore;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.*;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.HashMap;
import java.util.Optional;

public final class DerbyTrainingSessionStore implements TrainingSessionStore {
    private final String url;

    public DerbyTrainingSessionStore(Path database) {
        Path path = database.toAbsolutePath().normalize();
        url = "jdbc:derby:" + path;
        try {
            Files.createDirectories(path.getParent());
            try (Connection connection = DriverManager.getConnection(url + ";create=true")) {
                createTable(connection, """
                        CREATE TABLE training_session (
                            session_id VARCHAR(128) PRIMARY KEY,
                            training_date DATE NOT NULL,
                            plan_id VARCHAR(128) NOT NULL,
                            day_number INTEGER NOT NULL CHECK (day_number > 0)
                        )
                        """);
                createTable(connection, """
                        CREATE TABLE training_set (
                            session_id VARCHAR(128) NOT NULL REFERENCES training_session ON DELETE CASCADE,
                            exercise_order INTEGER NOT NULL,
                            exercise_id VARCHAR(128) NOT NULL,
                            exercise_name VARCHAR(512) NOT NULL,
                            unit VARCHAR(128) NOT NULL,
                            set_number INTEGER NOT NULL CHECK (set_number > 0),
                            actual_amount INTEGER NOT NULL CHECK (actual_amount > 0),
                            PRIMARY KEY (session_id, exercise_order, set_number)
                        )
                        """);
                createTable(connection, """
                        CREATE TABLE training_exercise_feeling (
                            session_id VARCHAR(128) NOT NULL REFERENCES training_session ON DELETE CASCADE,
                            exercise_order INTEGER NOT NULL,
                            feeling VARCHAR(32) NOT NULL,
                            PRIMARY KEY (session_id, exercise_order)
                        )
                        """);
            }
        } catch (IOException | SQLException e) {
            throw new PlanDataException("Could not initialise Derby training storage.", e);
        }
    }

    private static void createTable(Connection connection, String sql) throws SQLException {
        try (Statement statement = connection.createStatement()) {
            statement.executeUpdate(sql);
        } catch (SQLException e) {
            if (!"X0Y32".equals(e.getSQLState())) {
                throw e;
            }
        }
    }

    @Override
    public void save(TrainingSession session) {
        try (Connection connection = DriverManager.getConnection(url)) {
            connection.setAutoCommit(false);
            try (Statement lock = connection.createStatement();
                 PreparedStatement delete = connection.prepareStatement(
                         "DELETE FROM training_session WHERE session_id = ?");
                 PreparedStatement insert = connection.prepareStatement(
                         "INSERT INTO training_session VALUES (?, ?, ?, ?)")) {
                lock.executeUpdate("LOCK TABLE training_session IN EXCLUSIVE MODE");
                delete.setString(1, session.getSessionId());
                delete.executeUpdate();
                insert.setString(1, session.getSessionId());
                insert.setDate(2, Date.valueOf(session.getDate()));
                insert.setString(3, session.getPlanId());
                insert.setInt(4, session.getDayNumber());
                insert.executeUpdate();
                insertSets(connection, session);
                insertFeelings(connection, session);
                connection.commit();
            } catch (SQLException | RuntimeException e) {
                rollback(connection, e);
                throw e;
            }
        } catch (SQLException e) {
            throw new PlanDataException("Could not save the training session to Derby.", e);
        }
    }

    private static void rollback(Connection connection, Exception failure) {
        try {
            connection.rollback();
        } catch (SQLException e) {
            failure.addSuppressed(e);
        }
    }

    private static void insertSets(Connection connection, TrainingSession session) throws SQLException {
        try (PreparedStatement insert = connection.prepareStatement(
                "INSERT INTO training_set VALUES (?, ?, ?, ?, ?, ?, ?)")) {
            int position = 0;
            for (ExerciseResult exercise : session.getResults()) {
                position++;
                for (SetResult set : exercise.getSets()) {
                    insert.setString(1, session.getSessionId());
                    insert.setInt(2, position);
                    insert.setString(3, exercise.getExerciseId());
                    insert.setString(4, exercise.getExerciseName());
                    insert.setString(5, exercise.getUnit());
                    insert.setInt(6, set.getSetNumber());
                    insert.setInt(7, set.getActualAmount());
                    insert.addBatch();
                }
            }
            insert.executeBatch();
        }
    }

    private static void insertFeelings(Connection connection, TrainingSession session) throws SQLException {
        try (PreparedStatement insert = connection.prepareStatement(
                "INSERT INTO training_exercise_feeling VALUES (?, ?, ?)")) {
            int position = 0;
            for (ExerciseResult exercise : session.getResults()) {
                position++;
                if (exercise.getFeeling() == null) continue;
                insert.setString(1, session.getSessionId());
                insert.setInt(2, position);
                insert.setString(3, exercise.getFeeling().name());
                insert.addBatch();
            }
            insert.executeBatch();
        }
    }

    @Override
    public List<TrainingSession> findAll() {
        return readSessions(null);
    }

    @Override
    public Optional<TrainingSession> findById(String sessionId) {
        if (sessionId == null || sessionId.isBlank()) {
            throw new IllegalArgumentException("Session ID is required.");
        }
        return readSessions(sessionId.trim()).stream().findFirst();
    }

    private List<TrainingSession> readSessions(String id) {
        String sql = "SELECT session_id, training_date, plan_id, day_number FROM training_session"
                + (id == null ? "" : " WHERE session_id = ?")
                + " ORDER BY training_date DESC, session_id";
        try (Connection connection = DriverManager.getConnection(url)) {
            connection.setTransactionIsolation(Connection.TRANSACTION_REPEATABLE_READ);
            connection.setAutoCommit(false);
            try (PreparedStatement query = connection.prepareStatement(sql)) {
                if (id != null) {
                    query.setString(1, id);
                }
                List<TrainingSession> sessions = new ArrayList<>();
                try (ResultSet rows = query.executeQuery()) {
                    while (rows.next()) {
                        String sessionId = rows.getString(1);
                        sessions.add(new TrainingSession(sessionId, rows.getDate(2).toLocalDate(),
                                rows.getString(3), rows.getInt(4), readExercises(connection, sessionId)));
                    }
                }
                connection.commit();
                return List.copyOf(sessions);
            } catch (SQLException | RuntimeException e) {
                rollback(connection, e);
                throw new PlanDataException("Could not reconstruct saved Derby training data.", e);
            }
        } catch (SQLException e) {
            throw new PlanDataException("Could not read training sessions from Derby.", e);
        }
    }

    private static List<ExerciseResult> readExercises(Connection connection, String id)
            throws SQLException {
        Map<Integer, ExerciseFeeling> feelings = new HashMap<>();
        try (PreparedStatement query = connection.prepareStatement(
                "SELECT exercise_order, feeling FROM training_exercise_feeling WHERE session_id = ?")) {
            query.setString(1, id);
            try (ResultSet rows = query.executeQuery()) {
                while (rows.next()) feelings.put(rows.getInt(1), ExerciseFeeling.valueOf(rows.getString(2)));
            }
        }
        try (PreparedStatement query = connection.prepareStatement("""
                SELECT exercise_order, exercise_id, exercise_name, unit, set_number, actual_amount
                FROM training_set WHERE session_id = ? ORDER BY exercise_order, set_number
                """)) {
            query.setString(1, id);
            List<ExerciseResult> exercises = new ArrayList<>();
            try (ResultSet rows = query.executeQuery()) {
                boolean hasRow = rows.next();
                while (hasRow) {
                    int position = rows.getInt(1);
                    String exerciseId = rows.getString(2);
                    String name = rows.getString(3);
                    String unit = rows.getString(4);
                    List<SetResult> sets = new ArrayList<>();
                    do {
                        sets.add(new SetResult(rows.getInt(5), rows.getInt(6)));
                        hasRow = rows.next();
                    } while (hasRow && rows.getInt(1) == position);
                    exercises.add(new ExerciseResult(exerciseId, name, unit, sets,
                            feelings.get(position)));
                }
            }
            return exercises;
        }
    }
}
