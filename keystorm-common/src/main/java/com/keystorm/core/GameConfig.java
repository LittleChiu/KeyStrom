package com.keystorm.core;

public class GameConfig {
    public static final int SCREEN_WIDTH = 800;
    public static final int SCREEN_HEIGHT = 600;

    // 游戏核心机制参数
    public static final int WORD_SPAWN_INTERVAL_MS = 2000; // 每 2 秒生成一次
    public static final int WORD_FALL_DURATION_MS = 20000; // 20 秒掉落到底部 (速度提升)
    public static final int WORDS_PER_SPAWN_MIN = 1;
    public static final int WORDS_PER_SPAWN_MAX = 3;

    // 游戏配置
    public static final double INITIAL_SPEED_MULTIPLIER = 1.0;
    public static final double SPEED_INCREASE_PER_SEC = 0.01; // 每秒增加 1%

    public static double calculateDynamicSpeed(long elapsedMillis) {
        double elapsedSeconds = elapsedMillis / 1000.0;
        return INITIAL_SPEED_MULTIPLIER + (elapsedSeconds * SPEED_INCREASE_PER_SEC);
    }

    public static double getRandomSpeed() {
        return (1.0 + Math.random() * 2.0);
    }

    // 物理场景与布局坐标
    public static final double WALL_Y = SCREEN_HEIGHT - 50;
    public static final double SPAWN_Y = -30;

    public static double calculateBaseSpeed() {
        double distance = WALL_Y - SPAWN_Y;
        double seconds = WORD_FALL_DURATION_MS / 1000.0;
        double pixelsPerSecond = distance / seconds;
        return pixelsPerSecond / 60.0; // 换算为每帧位移（假设 60 FPS）
    }

    public static final int MAX_WORD_LENGTH_DISPLAY = 200; // Approximate width in pixels to prevent overflow
}
