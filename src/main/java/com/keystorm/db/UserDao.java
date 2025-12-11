package com.keystorm.db;

import com.keystorm.core.model.User;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;

public class UserDao {

    public static void saveOrUpdateUser(User user) {
        String sql = "INSERT INTO users(id, ip, high_score) VALUES(?, ?, ?) " +
                "ON CONFLICT(id) DO UPDATE SET ip=excluded.ip, high_score=excluded.high_score;"; // Upsert if supported
                                                                                                 // or manual check

        // SQLite upsert support details:
        // Newer SQLite supports ON CONFLICT. If not, we might need check then insert.
        // Assuming reasonably new sqlite-jdbc.
        // Fallback: INSERT OR REPLACE
        sql = "INSERT OR REPLACE INTO users(id, ip, high_score) VALUES(?, ?, ?)";

        try (Connection conn = DatabaseManager.getConnection();
                PreparedStatement pstmt = conn.prepareStatement(sql)) {
            pstmt.setString(1, user.getId());
            pstmt.setString(2, user.getIp());
            pstmt.setLong(3, user.getHighScore());
            pstmt.executeUpdate();
        } catch (SQLException e) {
            e.printStackTrace();
        }
    }

    public static User getUser(String id) {
        String sql = "SELECT * FROM users WHERE id = ?";
        try (Connection conn = DatabaseManager.getConnection();
                PreparedStatement pstmt = conn.prepareStatement(sql)) {
            pstmt.setString(1, id);
            ResultSet rs = pstmt.executeQuery();
            if (rs.next()) {
                User u = new User(rs.getString("id"), rs.getString("ip"));
                u.setHighScore(rs.getLong("high_score"));
                return u;
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return null;
    }
}
