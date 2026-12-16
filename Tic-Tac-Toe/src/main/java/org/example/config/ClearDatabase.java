package org.example.config;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.Statement;

/**
 * A utility class to clear all data from specific tables in the PostgreSQL database.
 * <p>
 * This class connects to a PostgreSQL database and truncates the tables:
 * {@code moves}, {@code game_results}, {@code invitations}, and {@code games}.
 * The {@code RESTART IDENTITY CASCADE} option resets the primary key sequences
 * and cascades deletions to dependent records.
 * </p>
 */

public class ClearDatabase {

    public static void main(String[] args) {
        String url = "jdbc:postgresql://localhost:5433/tictactoe";
        String user = "postgres";
        String password = "123";

        String truncateSQL = """
            TRUNCATE TABLE moves, game_results, invitations, games RESTART IDENTITY CASCADE;
        """;

        try (Connection conn = DriverManager.getConnection(url, user, password);
             Statement stmt = conn.createStatement()) {

            stmt.executeUpdate(truncateSQL);
            System.out.println("All data has been cleared successfully.");

        } catch (Exception e) {
            e.printStackTrace();
        }
    }
}