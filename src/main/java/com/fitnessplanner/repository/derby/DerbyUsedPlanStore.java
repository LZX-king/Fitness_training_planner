package com.fitnessplanner.repository.derby;

import com.fitnessplanner.exception.PlanDataException;
import com.fitnessplanner.model.UsedPlan;
import com.fitnessplanner.repository.UsedPlanStore;

import java.nio.file.Path;
import java.sql.Connection;
import java.sql.Date;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Timestamp;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/** Keeps one row per used plan; training sessions remain in the shared session tables. */
public final class DerbyUsedPlanStore implements UsedPlanStore {
    private final String url;

    /** Selection and session tables must already exist when backfilling legacy data. */
    public DerbyUsedPlanStore(Path databasePath) {
        url = "jdbc:derby:" + databasePath.toAbsolutePath().normalize();
        try (Connection connection = DriverManager.getConnection(url)) {
            ensureTable(connection);
            backfill(connection);
        } catch (SQLException e) {
            throw new PlanDataException("Could not initialise used plan history.", e);
        }
    }

    static void ensureTable(Connection connection) throws SQLException {
        try (Statement statement = connection.createStatement()) {
            statement.executeUpdate("""
                    CREATE TABLE user_plan (
                        plan_id VARCHAR(128) PRIMARY KEY,
                        first_selected_at TIMESTAMP,
                        last_selected_at TIMESTAMP,
                        rating SMALLINT CHECK (rating BETWEEN 0 AND 5)
                    )
                    """);
        } catch (SQLException e) {
            if (!"X0Y32".equals(e.getSQLState())) throw e;
        }
    }

    /** Idempotently discover plans from older selection/session data without inventing selection times. */
    private static void backfill(Connection connection) throws SQLException {
        connection.setAutoCommit(false);
        try {
            try (Statement lock = connection.createStatement()) {
                lock.executeUpdate("LOCK TABLE selected_plan IN EXCLUSIVE MODE");
                lock.executeUpdate("LOCK TABLE user_plan IN EXCLUSIVE MODE");
            }
            Set<String> existing = new HashSet<>();
            try (Statement query = connection.createStatement();
                 ResultSet rows = query.executeQuery("SELECT plan_id FROM user_plan")) {
                while (rows.next()) existing.add(rows.getString(1));
            }
            try (Statement query = connection.createStatement();
                 ResultSet rows = query.executeQuery("SELECT DISTINCT plan_id FROM training_session")) {
                while (rows.next()) {
                    String id = rows.getString(1);
                    if (existing.add(id)) insert(connection, id, null);
                }
            }
            try (Statement query = connection.createStatement();
                 ResultSet rows = query.executeQuery(
                         "SELECT plan_id, saved_at FROM selected_plan WHERE slot = 1")) {
                if (rows.next()) {
                    String id = rows.getString(1);
                    Timestamp savedAt = rows.getTimestamp(2);
                    if (existing.add(id)) {
                        insert(connection, id, savedAt);
                    } else {
                        try (PreparedStatement update = connection.prepareStatement("""
                                UPDATE user_plan SET
                                    first_selected_at = COALESCE(first_selected_at, ?),
                                    last_selected_at = COALESCE(last_selected_at, ?)
                                WHERE plan_id = ?
                                """)) {
                            update.setTimestamp(1, savedAt);
                            update.setTimestamp(2, savedAt);
                            update.setString(3, id);
                            update.executeUpdate();
                        }
                    }
                }
            }
            connection.commit();
        } catch (SQLException | RuntimeException e) {
            try { connection.rollback(); } catch (SQLException rollback) { e.addSuppressed(rollback); }
            throw e;
        }
    }

    private static void insert(Connection connection, String id, Timestamp selectedAt)
            throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement(
                "INSERT INTO user_plan (plan_id, first_selected_at, last_selected_at) VALUES (?, ?, ?)")) {
            statement.setString(1, id);
            statement.setTimestamp(2, selectedAt);
            statement.setTimestamp(3, selectedAt);
            statement.executeUpdate();
        }
    }

    @Override
    public List<UsedPlan> findAll() {
        try (Connection connection = DriverManager.getConnection(url);
             Statement query = connection.createStatement();
             ResultSet rows = query.executeQuery("""
                     SELECT u.plan_id, u.first_selected_at, u.last_selected_at, u.rating,
                            COUNT(s.session_id) AS session_count,
                            MAX(s.training_date) AS last_trained_on
                     FROM user_plan u LEFT JOIN training_session s ON u.plan_id = s.plan_id
                     GROUP BY u.plan_id, u.first_selected_at, u.last_selected_at, u.rating
                     """)) {
            List<UsedPlan> plans = new ArrayList<>();
            while (rows.next()) {
                Timestamp first = rows.getTimestamp("first_selected_at");
                Timestamp last = rows.getTimestamp("last_selected_at");
                Date trained = rows.getDate("last_trained_on");
                int rating = rows.getInt("rating");
                boolean unrated = rows.wasNull();
                plans.add(new UsedPlan(rows.getString("plan_id"),
                        first == null ? null : first.toLocalDateTime(),
                        last == null ? null : last.toLocalDateTime(),
                        rows.getInt("session_count"),
                        trained == null ? null : trained.toLocalDate(),
                        unrated ? null : rating));
            }
            plans.sort(Comparator.comparing(UsedPlan::lastSelectedAt,
                    Comparator.nullsLast(Comparator.reverseOrder()))
                    .thenComparing(UsedPlan::lastTrainedOn,
                            Comparator.nullsLast(Comparator.reverseOrder()))
                    .thenComparing(UsedPlan::planId));
            return List.copyOf(plans);
        } catch (SQLException e) {
            throw new PlanDataException("Could not read used plan history.", e);
        }
    }

    @Override
    public void rate(String planId, int stars) {
        if (planId == null || planId.isBlank() || stars < 0 || stars > 5) {
            throw new IllegalArgumentException("Choose a used plan and a rating from 0 to 5.");
        }
        try (Connection connection = DriverManager.getConnection(url);
             PreparedStatement update = connection.prepareStatement(
                     "UPDATE user_plan SET rating = ? WHERE plan_id = ?")) {
            update.setInt(1, stars);
            update.setString(2, planId);
            if (update.executeUpdate() == 0) {
                throw new IllegalArgumentException("This plan has not been used yet.");
            }
        } catch (SQLException e) {
            throw new PlanDataException("Could not save the plan rating.", e);
        }
    }
}
