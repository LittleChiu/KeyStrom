package com.keystorm.db;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.sql.Statement;

public class DatabaseManager {
    private static final String DB_URL = "jdbc:sqlite:keystorm.db";

    public static void initDatabase() {
        try (Connection conn = getConnection();
                Statement stmt = conn.createStatement()) {

            // User Table
            String sqlUser = "CREATE TABLE IF NOT EXISTS users (" +
                    "id TEXT PRIMARY KEY, " +
                    "ip TEXT, " +
                    "high_score INTEGER DEFAULT 0" +
                    ");";
            stmt.execute(sqlUser);

            // History/Score Table
            String sqlScore = "CREATE TABLE IF NOT EXISTS scores (" +
                    "id INTEGER PRIMARY KEY AUTOINCREMENT, " +
                    "user_id TEXT, " +
                    "score INTEGER, " +
                    "date_time INTEGER, " +
                    "opponent_id TEXT, " +
                    "result TEXT" +
                    ");";
            stmt.execute(sqlScore);

        } catch (SQLException e) {
            e.printStackTrace();
        }
    }

    public static Connection getConnection() throws SQLException {
        return DriverManager.getConnection(DB_URL);
    }
}
