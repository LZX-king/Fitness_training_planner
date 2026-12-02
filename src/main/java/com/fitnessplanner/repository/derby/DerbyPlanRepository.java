package com.fitnessplanner.repository.derby;

import com.fitnessplanner.exception.PlanDataException;
import com.fitnessplanner.model.Exercise;
import com.fitnessplanner.model.PlanDay;
import com.fitnessplanner.model.TrainingPlan;
import com.fitnessplanner.model.enums.ExperienceLevel;
import com.fitnessplanner.model.enums.TrainingGoal;
import com.fitnessplanner.repository.PlanRepository;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.*;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/** Preset plans stored in Derby; CSV is only an import source. */
public final class DerbyPlanRepository implements PlanRepository {
    private final String url;

    public DerbyPlanRepository(Path databasePath) {
        Path path = databasePath.toAbsolutePath().normalize();
        url = "jdbc:derby:" + path;
        try {
            Files.createDirectories(path.getParent());
            try (Connection connection = DriverManager.getConnection(url + ";create=true")) {
                createTable(connection, """
                        CREATE TABLE preset_plan (
                            plan_id VARCHAR(128) PRIMARY KEY,
                            display_order INTEGER NOT NULL UNIQUE,
                            plan_name VARCHAR(512) NOT NULL,
                            level_code VARCHAR(8) NOT NULL,
                            goal_code VARCHAR(8) NOT NULL,
                            days_per_week INTEGER NOT NULL,
                            minutes INTEGER NOT NULL,
                            setting VARCHAR(512) NOT NULL,
                            equipment VARCHAR(1024) NOT NULL,
                            summary VARCHAR(32672) NOT NULL
                        )
                        """);
                createTable(connection, """
                        CREATE TABLE preset_day (
                            plan_id VARCHAR(128) NOT NULL REFERENCES preset_plan,
                            day_number INTEGER NOT NULL,
                            day_order INTEGER NOT NULL,
                            theme VARCHAR(512) NOT NULL,
                            PRIMARY KEY (plan_id, day_number)
                        )
                        """);
                createTable(connection, """
                        CREATE TABLE preset_exercise (
                            exercise_id VARCHAR(128) PRIMARY KEY,
                            plan_id VARCHAR(128) NOT NULL,
                            day_number INTEGER NOT NULL,
                            exercise_order INTEGER NOT NULL,
                            exercise_name VARCHAR(512) NOT NULL,
                            planned_sets INTEGER NOT NULL,
                            planned_amount INTEGER NOT NULL,
                            unit VARCHAR(128) NOT NULL,
                            equipment VARCHAR(1024) NOT NULL,
                            note VARCHAR(32672) NOT NULL,
                            high_impact SMALLINT NOT NULL,
                            source_id VARCHAR(512) NOT NULL,
                            FOREIGN KEY (plan_id, day_number) REFERENCES preset_day,
                            UNIQUE (plan_id, day_number, exercise_order)
                        )
                        """);
            }
        } catch (IOException | SQLException e) {
            throw new PlanDataException("Could not initialise Derby preset plans.", e);
        }
    }

    private static void createTable(Connection connection, String sql) throws SQLException {
        try (Statement statement = connection.createStatement()) {
            statement.executeUpdate(sql);
        } catch (SQLException e) {
            if (!"X0Y32".equals(e.getSQLState())) throw e;
        }
    }

    /** On normal startup, seed only an empty database. */
    public void importIfEmpty(PlanRepository source) {
        importPlans(source, false);
    }

    /** Explicit maintenance operation; replaces the preset catalog atomically. */
    public void replaceFrom(PlanRepository source) {
        importPlans(source, true);
    }

    private void importPlans(PlanRepository source, boolean replace) {
        List<TrainingPlan> plans = source.findAll();
        if (plans.isEmpty()) throw new PlanDataException("The preset plan source is empty.");
        try (Connection connection = DriverManager.getConnection(url)) {
            connection.setAutoCommit(false);
            try {
                try (Statement statement = connection.createStatement()) {
                    statement.executeUpdate("LOCK TABLE preset_plan IN EXCLUSIVE MODE");
                    try (ResultSet count = statement.executeQuery("SELECT COUNT(*) FROM preset_plan")) {
                        count.next();
                        if (!replace && count.getInt(1) > 0) {
                            connection.commit();
                            return;
                        }
                    }
                    if (replace) {
                        statement.executeUpdate("DELETE FROM preset_exercise");
                        statement.executeUpdate("DELETE FROM preset_day");
                        statement.executeUpdate("DELETE FROM preset_plan");
                    }
                }
                writePlans(connection, plans);
                connection.commit();
            } catch (SQLException | RuntimeException e) {
                try { connection.rollback(); } catch (SQLException rollback) { e.addSuppressed(rollback); }
                throw e;
            }
        } catch (SQLException e) {
            throw new PlanDataException("Could not import preset plans into Derby.", e);
        }
    }

    private static void writePlans(Connection connection, List<TrainingPlan> plans) throws SQLException {
        try (PreparedStatement planInsert = connection.prepareStatement(
                "INSERT INTO preset_plan VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?)");
             PreparedStatement dayInsert = connection.prepareStatement(
                     "INSERT INTO preset_day VALUES (?, ?, ?, ?)");
             PreparedStatement exerciseInsert = connection.prepareStatement(
                     "INSERT INTO preset_exercise VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)")) {
            int planOrder = 0;
            for (TrainingPlan plan : plans) {
                planInsert.setString(1, plan.getId());
                planInsert.setInt(2, ++planOrder);
                planInsert.setString(3, plan.getName());
                planInsert.setString(4, plan.getLevel().getCode());
                planInsert.setString(5, plan.getGoal().getCode());
                planInsert.setInt(6, plan.getDaysPerWeek());
                planInsert.setInt(7, plan.getMinutes());
                planInsert.setString(8, plan.getSetting());
                planInsert.setString(9, plan.getEquipment());
                planInsert.setString(10, plan.getSummary());
                planInsert.executeUpdate();
                int dayOrder = 0;
                for (PlanDay day : plan.getDays()) {
                    dayInsert.setString(1, plan.getId());
                    dayInsert.setInt(2, day.getDayNumber());
                    dayInsert.setInt(3, ++dayOrder);
                    dayInsert.setString(4, day.getTheme());
                    dayInsert.executeUpdate();
                    int exerciseOrder = 0;
                    for (Exercise exercise : day.getExercises()) {
                        exerciseInsert.setString(1, exercise.getExerciseId());
                        exerciseInsert.setString(2, plan.getId());
                        exerciseInsert.setInt(3, day.getDayNumber());
                        exerciseInsert.setInt(4, ++exerciseOrder);
                        exerciseInsert.setString(5, exercise.getName());
                        exerciseInsert.setInt(6, exercise.getSets());
                        exerciseInsert.setInt(7, exercise.getAmount());
                        exerciseInsert.setString(8, exercise.getUnit());
                        exerciseInsert.setString(9, exercise.getEquipment());
                        exerciseInsert.setString(10, exercise.getNote());
                        exerciseInsert.setInt(11, exercise.isHighImpact() ? 1 : 0);
                        exerciseInsert.setString(12, exercise.getSourceId());
                        exerciseInsert.executeUpdate();
                    }
                }
            }
        }
    }

    @Override
    public List<TrainingPlan> findAll() {
        try (Connection connection = DriverManager.getConnection(url);
             PreparedStatement query = connection.prepareStatement(
                     "SELECT * FROM preset_plan ORDER BY display_order");
             ResultSet rows = query.executeQuery()) {
            List<TrainingPlan> plans = new ArrayList<>();
            while (rows.next()) plans.add(readPlan(connection, rows));
            return List.copyOf(plans);
        } catch (SQLException | IllegalArgumentException e) {
            throw new PlanDataException("Could not read Derby preset plans.", e);
        }
    }

    @Override
    public Optional<TrainingPlan> findById(String planId) {
        if (planId == null || planId.isBlank()) return Optional.empty();
        try (Connection connection = DriverManager.getConnection(url);
             PreparedStatement query = connection.prepareStatement(
                     "SELECT * FROM preset_plan WHERE UPPER(plan_id) = UPPER(?)")) {
            query.setString(1, planId.trim());
            try (ResultSet rows = query.executeQuery()) {
                return rows.next() ? Optional.of(readPlan(connection, rows)) : Optional.empty();
            }
        } catch (SQLException | IllegalArgumentException e) {
            throw new PlanDataException("Could not read the Derby preset plan.", e);
        }
    }

    private static TrainingPlan readPlan(Connection connection, ResultSet row) throws SQLException {
        String id = row.getString("plan_id");
        return new TrainingPlan(id, row.getString("plan_name"),
                ExperienceLevel.fromCode(row.getString("level_code")),
                TrainingGoal.fromCode(row.getString("goal_code")),
                row.getInt("days_per_week"), row.getInt("minutes"),
                row.getString("setting"), row.getString("equipment"),
                row.getString("summary"), readDays(connection, id));
    }

    private static List<PlanDay> readDays(Connection connection, String id) throws SQLException {
        try (PreparedStatement query = connection.prepareStatement(
                "SELECT day_number, theme FROM preset_day WHERE plan_id = ? ORDER BY day_order")) {
            query.setString(1, id);
            List<PlanDay> days = new ArrayList<>();
            try (ResultSet rows = query.executeQuery()) {
                while (rows.next()) {
                    int day = rows.getInt(1);
                    days.add(new PlanDay(day, rows.getString(2), readExercises(connection, id, day)));
                }
            }
            return days;
        }
    }

    private static List<Exercise> readExercises(Connection connection, String id, int day)
            throws SQLException {
        try (PreparedStatement query = connection.prepareStatement(
                "SELECT * FROM preset_exercise WHERE plan_id = ? AND day_number = ? ORDER BY exercise_order")) {
            query.setString(1, id);
            query.setInt(2, day);
            List<Exercise> exercises = new ArrayList<>();
            try (ResultSet rows = query.executeQuery()) {
                while (rows.next()) exercises.add(new Exercise(rows.getString("exercise_id"),
                        rows.getString("exercise_name"), rows.getInt("planned_sets"),
                        rows.getInt("planned_amount"), rows.getString("unit"),
                        rows.getString("equipment"), rows.getString("note"),
                        rows.getInt("high_impact") == 1, rows.getString("source_id")));
            }
            return exercises;
        }
    }
}
