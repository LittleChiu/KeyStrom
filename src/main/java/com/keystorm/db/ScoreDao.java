package com.keystorm.db;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

public class ScoreDao {

    public static void addScore(String userId, long score, String opponentId, String result) {
        String sql = "INSERT INTO scores(user_id, score, date_time, opponent_id, result) VALUES(?, ?, ?, ?, ?)";
        try (Connection conn = DatabaseManager.getConnection();
                PreparedStatement pstmt = conn.prepareStatement(sql)) {
            pstmt.setString(1, userId);
            pstmt.setLong(2, score);
            pstmt.setLong(3, System.currentTimeMillis());
            pstmt.setString(4, opponentId != null ? opponentId : "单人练习");
            pstmt.setString(5, result);
            pstmt.executeUpdate();
        } catch (SQLException e) {
            e.printStackTrace();
        }
    }

    public static List<String> getHistory(String userId) {
        List<String> history = new ArrayList<>();
        String sql = "SELECT * FROM scores WHERE user_id = ? ORDER BY date_time DESC LIMIT 20";
        try (Connection conn = DatabaseManager.getConnection();
                PreparedStatement pstmt = conn.prepareStatement(sql)) {
            pstmt.setString(1, userId);
            ResultSet rs = pstmt.executeQuery();
            while (rs.next()) {
                long date = rs.getLong("date_time");
                long score = rs.getLong("score");
                String opp = rs.getString("opponent_id");
                String res = rs.getString("result");
                history.add(String.format("时间: %tF %tT | 分数: %d | 对手: %s | 结果: %s", date, date, score, opp, res));
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return history;
    }
}
