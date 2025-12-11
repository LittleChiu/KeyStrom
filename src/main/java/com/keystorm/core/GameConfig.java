package com.keystorm.core;

public class GameConfig {
    public static final int SCREEN_WIDTH = 800;
    public static final int SCREEN_HEIGHT = 600;

    // Mechanics
    public static final int WORD_SPAWN_INTERVAL_MS = 5000; // 5 seconds
    public static final int WORD_FALL_DURATION_MS = 30000; // 30 seconds to fall

    // 游戏配置
    public static double SPEED_MULTIPLIER = 1.0; // 速度倍率

    public static double getRandomSpeed() {
        return (1.0 + Math.random() * 2.0); // Base speed 1.0-3.0
    }

    // Physics
    public static final double WALL_Y = SCREEN_HEIGHT - 50; // Defense wall position
    public static final double SPAWN_Y = -30;

    // Based on duration and distance, we can calculate speed
    // Distance = WALL_Y - SPAWN_Y
    // Speed (pixels/sec) = Distance / (Duration / 1000)
    // Updates/sec = 60
    // Speed per frame = Speed / 60

    public static double calculateBaseSpeed() {
        double distance = WALL_Y - SPAWN_Y;
        double seconds = WORD_FALL_DURATION_MS / 1000.0;
        double pixelsPerSecond = distance / seconds;
        return pixelsPerSecond / 60.0; // Per frame (assuming 60 FPS)
    }

    public static final int MAX_WORD_LENGTH_DISPLAY = 200; // Approximate width in pixels to prevent overflow
}
