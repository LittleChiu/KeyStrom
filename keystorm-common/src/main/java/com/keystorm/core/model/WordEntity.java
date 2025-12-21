package com.keystorm.core.model;

import java.awt.Color;
import java.util.UUID;

import lombok.Data;

@Data
public class WordEntity {
    private final String id;
    private final String text;
    private double x;
    private double y;
    private double speed;
    private boolean matched;
    private int matchedLength; // How many characters have been matched so far

    // Visual properties
    private Color color;

    public WordEntity(String text, double x, double y, double speed) {
        this.id = UUID.randomUUID().toString();
        this.text = text;
        this.x = x;
        this.y = y;
        this.speed = speed;
        this.matched = false;
        this.matchedLength = 0;
        this.color = Color.WHITE; // Default color
    }

    public void update(double deltaTime) {
        // y += speed * deltaTime;
        // Assuming fixed time step based calling for now, or just per frame
        // speed is pixels per update
        y += speed;
    }
}
