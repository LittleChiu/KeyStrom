package com.keystorm.core;

import com.keystorm.core.model.WordEntity;

public interface GameListener {
    void onScoreUpdated(long score);

    void onGameOver(long finalScore);

    void onWordEliminated(WordEntity word, int points);

    void onWallDamaged(int currentWallHealth); // For future wall health logic

    void onGameStateChanged(String state); // READY, PLAYING, ENDED
}
