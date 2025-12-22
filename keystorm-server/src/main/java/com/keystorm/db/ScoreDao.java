package com.keystorm.db;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

public class ScoreDao {

    public static void addScore(String userId, long score, String opponentId, long opponentScore, String result) {
        String sql = "INSERT INTO scores(user_id, score, date_time, opponent_id, result, opponent_score) VALUES(?, ?, ?, ?, ?, ?)";
        try (Connection conn = DatabaseManager.getConnection();
                PreparedStatement pstmt = conn.prepareStatement(sql)) {
            pstmt.setString(1, userId);
            pstmt.setLong(2, score);
            pstmt.setLong(3, System.currentTimeMillis());
            pstmt.setString(4, opponentId != null ? opponentId : "单人练习");
            pstmt.setString(5, result);
            pstmt.setLong(6, opponentScore);
            pstmt.executeUpdate();

            // 同步更新用户表中的最高分
            updateUserHighScore(userId, score);
        } catch (SQLException e) {
            e.printStackTrace();
        }
    }

    private static void updateUserHighScore(String userId, long newScore) {
        String sql = "UPDATE users SET high_score = ? WHERE id = ? AND high_score < ?";
        try (Connection conn = DatabaseManager.getConnection();
                PreparedStatement pstmt = conn.prepareStatement(sql)) {
            pstmt.setLong(1, newScore);
            pstmt.setString(2, userId);
            pstmt.setLong(3, newScore);
            int updated = pstmt.executeUpdate();

            // 如果用户不存在，则创建新用户
            if (updated == 0) {
                String checkSql = "SELECT id FROM users WHERE id = ?";
                try (PreparedStatement checkStmt = conn.prepareStatement(checkSql)) {
                    checkStmt.setString(1, userId);
                    if (!checkStmt.executeQuery().next()) {
                        String insertSql = "INSERT INTO users(id, ip, high_score) VALUES(?, '127.0.0.1', ?)";
                        try (PreparedStatement insStmt = conn.prepareStatement(insertSql)) {
                            insStmt.setString(1, userId);
                            insStmt.setLong(2, newScore);
                            insStmt.executeUpdate();
                        }
                    }
                }
            }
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
                long oppScore = rs.getLong("opponent_score");
                String res = rs.getString("result");

                String oppStr = String.format("%s(%d)", opp, oppScore);
                String dateStr = String.format("%tF %tT", date, date);

                StringBuilder sb = new StringBuilder();
                sb.append(padRight(dateStr, 21)).append("| ");
                sb.append(padRight(String.valueOf(score), 8)).append("| ");
                sb.append(padRight(oppStr, 20)).append("| ");
                sb.append(res);

                history.add(sb.toString());
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return history;
    }

    private static int getDisplayWidth(String s) {
        if (s == null)
            return 0;
        int len = 0;
        for (int i = 0; i < s.length(); i++) {
            len += (s.charAt(i) > 255) ? 2 : 1;
        }
        return len;
    }

    private static String padRight(String s, int width) {
        int current = getDisplayWidth(s);
        StringBuilder sb = new StringBuilder(s == null ? "" : s);
        while (current < width) {
            sb.append(' ');
            current++;
        }
        return sb.toString();
    }

    public static String getGlobalLeaderboard() {
        StringBuilder sb = new StringBuilder();
        // 统计每个人获得 '胜利' 的次数
        String sql = "SELECT user_id, COUNT(*) as win_count FROM scores WHERE result = '胜利' GROUP BY user_id ORDER BY win_count DESC LIMIT 10";
        try (Connection conn = DatabaseManager.getConnection();
                PreparedStatement pstmt = conn.prepareStatement(sql);
                ResultSet rs = pstmt.executeQuery()) {
            int rank = 1;
            while (rs.next()) {
                sb.append(rank++).append(". ")
                        .append(rs.getString("user_id")).append(" - ")
                        .append(rs.getInt("win_count")).append(" 胜\n");
            }
        } catch (SQLException e) {
            e.printStackTrace();
            return "无法获取排行榜信息。";
        }
        return sb.length() > 0 ? sb.toString() : "暂无排行数据。";
    }

    public static String getUserStats(String userId) {
        int total = 0;
        int wins = 0;
        String sql = "SELECT result FROM scores WHERE user_id = ?";
        try (Connection conn = DatabaseManager.getConnection();
                PreparedStatement pstmt = conn.prepareStatement(sql)) {
            pstmt.setString(1, userId);
            ResultSet rs = pstmt.executeQuery();
            while (rs.next()) {
                total++;
                if ("胜利".equals(rs.getString("result"))) {
                    wins++;
                }
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }

        if (total == 0)
            return "新晋选手 (0战)";
        double winRate = (double) wins / total * 100;
        return String.format("%d战 / %d胜 (%.1f%%)", total, wins, winRate);
    }
}
