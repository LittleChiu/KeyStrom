package com.keystorm.db;

import java.sql.Connection;
import java.sql.SQLException;
import java.sql.Statement;

import com.keystorm.db.strategy.DatabaseStrategy;
import com.keystorm.db.strategy.MySQLStrategy;

public class DatabaseManager {
    private static DatabaseStrategy strategy = new MySQLStrategy();

    public static void setStrategy(DatabaseStrategy newStrategy) {
        strategy = newStrategy;
    }

    public static void initDatabase() {
        try (Connection conn = getConnection();
                Statement stmt = conn.createStatement()) {

            String autoInc = strategy.getAutoIncrementSql();
            String textType = strategy.getTextTypeSql();

            // 用户表
            String sqlUser = "CREATE TABLE IF NOT EXISTS users (" +
                    "id " + textType + " PRIMARY KEY, " +
                    "password VARCHAR(255), " +
                    "ip VARCHAR(255), " +
                    "high_score INTEGER DEFAULT 0" +
                    ");";
            stmt.execute(sqlUser);

            // 尝试添加密码字段（如果表已存在且无此字段）
            try {
                stmt.execute("ALTER TABLE users ADD COLUMN password VARCHAR(255)");
            } catch (SQLException e) {
                // Ignore if column already exists
            }

            // 战绩表
            String sqlScore = "CREATE TABLE IF NOT EXISTS scores (" +
                    "id INTEGER PRIMARY KEY " + autoInc + ", " +
                    "user_id " + textType + ", " +
                    "score INTEGER, " +
                    "date_time BIGINT, " +
                    "opponent_id " + textType + ", " +
                    "result VARCHAR(50), " +
                    "opponent_score INTEGER DEFAULT 0" +
                    ");";
            stmt.execute(sqlScore);

            try {
                stmt.execute("ALTER TABLE scores ADD COLUMN opponent_score INTEGER DEFAULT 0");
            } catch (SQLException e) {
                // Ignore
            }

        } catch (SQLException e) {
            e.printStackTrace();
        }
    }

    public static Connection getConnection() throws SQLException {
        return strategy.getConnection();
    }
}
