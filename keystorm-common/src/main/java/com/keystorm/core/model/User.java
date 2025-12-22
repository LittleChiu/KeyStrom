package com.keystorm.core.model;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class User {
    private String id;
    private String username; // 新增：用户名
    private String password; // 新增：密码（明文或简单哈希，用于简易实现）
    private String ip;
    private long highScore;

    // 战绩统计
    private int wins;
    private int losses;
    private int gamesPlayed;

    public User(String id, String ip) {
        this.id = id;
        this.ip = ip;
        this.highScore = 0;
    }
}
