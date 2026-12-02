package com.fitnessplanner.repository.derby;

import com.fitnessplanner.exception.PlanDataException;
import com.fitnessplanner.model.SelectedPlan;
import com.fitnessplanner.repository.PlanSelectionStore;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Timestamp;
import java.util.Optional;

/** Stores the single current plan selection in an embedded Derby database. */
public final class DerbyPlanSelectionStore implements PlanSelectionStore {
    private final String url;

    public DerbyPlanSelectionStore(Path databasePath) {
        Path path = databasePath.toAbsolutePath().normalize();
        url = "jdbc:derby:" + path;
        try {
            Files.createDirectories(path.getParent());
            try (Connection connection = DriverManager.getConnection(url + ";create=true");
                 Statement statement = connection.createStatement()) {
                statement.executeUpdate("""
                        CREATE TABLE selected_plan (
                            slot INTEGER PRIMARY KEY CHECK (slot = 1),
                            plan_id VARCHAR(128) NOT NULL,
                            plan_name VARCHAR(512) NOT NULL,
                            user_name VARCHAR(512),
                            saved_at TIMESTAMP NOT NULL
                        )
                        """);
            }
        } catch (SQLException e) {
            if (!"X0Y32".equals(e.getSQLState())) {
                throw new PlanDataException("Could not initialise the plan database.", e);
            }
        } catch (IOException e) {
            throw new PlanDataException("Could not create the database directory.", e);
        }
    }

    @Override
    public void save(SelectedPlan selection) {
        try (Connection connection = DriverManager.getConnection(url)) {
            connection.setAutoCommit(false);
            try (Statement lock = connection.createStatement()) {
                lock.executeUpdate("LOCK TABLE selected_plan IN EXCLUSIVE MODE");
                int updated = writeSelection(connection, """
                        UPDATE selected_plan SET plan_id = ?, plan_name = ?,
                            user_name = ?, saved_at = ? WHERE slot = 1
                        """, selection);
                if (updated == 0) {
                    writeSelection(connection, """
                            INSERT INTO selected_plan (plan_id, plan_name, user_name, saved_at, slot)
                            VALUES (?, ?, ?, ?, 1)
                            """, selection);
                }
                connection.commit();
            } catch (SQLException | RuntimeException e) {
                try {
                    connection.rollback();
                } catch (SQLException rollbackError) {
                    e.addSuppressed(rollbackError);
                }
                throw e;
            }
        } catch (SQLException e) {
            throw new PlanDataException("Could not save the selected plan to Derby.", e);
        }
    }

    private static int writeSelection(Connection connection, String sql, SelectedPlan selection)
            throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, selection.getPlanId());
            statement.setString(2, selection.getPlanName());
            statement.setString(3, selection.getUserName());
            statement.setTimestamp(4, Timestamp.valueOf(selection.getSavedAt()));
            return statement.executeUpdate();
        }
    }

    @Override
    public Optional<SelectedPlan> load() {
        try (Connection connection = DriverManager.getConnection(url);
             Statement statement = connection.createStatement();
             ResultSet rows = statement.executeQuery("""
                     SELECT plan_id, plan_name, user_name, saved_at
                     FROM selected_plan WHERE slot = 1
                     """)) {
            if (!rows.next()) {
                return Optional.empty();
            }
            return Optional.of(new SelectedPlan(rows.getString("plan_id"),
                    rows.getString("plan_name"), rows.getString("user_name"),
                    rows.getTimestamp("saved_at").toLocalDateTime()));
        } catch (SQLException e) {
            throw new PlanDataException("Could not read the selected plan from Derby.", e);
        }
    }
}
