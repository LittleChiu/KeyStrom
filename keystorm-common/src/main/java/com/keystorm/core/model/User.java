package com.keystorm.core.model;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class User {
    private String id;
    private String ip;
    private long highScore;

    public User(String id, String ip) {
        this.id = id;
        this.ip = ip;
        this.highScore = 0;
    }
}
