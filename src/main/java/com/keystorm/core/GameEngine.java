package com.keystorm.core;

import com.keystorm.core.model.WordEntity;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Iterator;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

public class GameEngine {
    private List<WordEntity> activeWords;
    private WordGenerator wordGenerator;
    private long score;
    private boolean isRunning;
    private GameListener listener;

    // Thread management
    private Thread gameLoopThread;
    private Thread spawnThread;

    // State
    private double currentWallWidth; // 墙壁宽度

    public GameEngine() {
        this.activeWords = Collections.synchronizedList(new ArrayList<>());
        this.wordGenerator = new WordGenerator();
    }

    public void setListener(GameListener listener) {
        this.listener = listener;
    }

    public synchronized void start() {
        if (isRunning)
            return;
        isRunning = true;
        score = 0;
        currentWallWidth = GameConfig.SCREEN_WIDTH; // 重置墙壁宽度
        activeWords.clear();

        // notify
        if (listener != null)
            listener.onGameStateChanged("PLAYING");

        // 启动游戏主循环
        gameLoopThread = new Thread(this::gameLoop, "GameLoop");
        gameLoopThread.start();

        // 启动单词生成循环
        spawnThread = new Thread(this::spawnLoop, "SpawnLoop");
        spawnThread.start();
    }

    public synchronized void stop() {
        isRunning = false;
        try {
            if (spawnThread != null)
                spawnThread.interrupt();
            if (gameLoopThread != null)
                gameLoopThread.interrupt();
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    public boolean isRunning() {
        return isRunning;
    }

    private void spawnLoop() {
        while (isRunning) {
            try {
                // Wait first? Requirement: "Open page... random generate"
                // "Every 5 seconds generate"
                Thread.sleep(GameConfig.WORD_SPAWN_INTERVAL_MS);

                if (!isRunning)
                    break;

                WordEntity word = wordGenerator.generateWord();
                if (word != null) {
                    activeWords.add(word);
                }
            } catch (InterruptedException e) {
                break;
            }
        }
    }

    private void gameLoop() {
        while (isRunning) {
            long startTime = System.currentTimeMillis();

            update();

            long elapsed = System.currentTimeMillis() - startTime;
            long wait = 16 - elapsed; // Target ~60 FPS

            if (wait > 0) {
                try {
                    Thread.sleep(wait);
                } catch (InterruptedException e) {
                    break;
                }
            }
        }
    }

    private void update() {
        // Use iterator to safely remove
        synchronized (activeWords) {
            Iterator<WordEntity> it = activeWords.iterator();
            while (it.hasNext()) {
                WordEntity w = it.next();
                // 应用速度倍率
                w.setY(w.getY() + w.getSpeed() * GameConfig.SPEED_MULTIPLIER);

                // Check collision with wall
                if (w.getY() + 20 >= GameConfig.WALL_Y) { // Assuming height 20
                    // Word hit wall
                    handleWallCollision(w); // Changed 'word' to 'w'
                    it.remove();
                }
            }
        }

        if (currentWallWidth <= 0) {
            gameOver();
        }
    }

    private void handleWallCollision(WordEntity word) {
        // "Display width same width defense wall eliminated"
        // Approximate width:
        double wordWidth = word.getText().length() * 10; // Simple approximation
        currentWallWidth -= wordWidth;
        if (currentWallWidth < 0)
            currentWallWidth = 0;

        if (listener != null) {
            listener.onWallDamaged((int) currentWallWidth);
        }
    }

    private void gameOver() {
        isRunning = false;
        if (listener != null) {
            listener.onGameOver(score);
            listener.onGameStateChanged("ENDED");
        }
        stop();
    }

    public void processInput(char key) {
        if (!isRunning)
            return;

        synchronized (activeWords) {
            boolean anyMatched = false;
            for (WordEntity word : activeWords) {
                String text = word.getText();
                int len = word.getMatchedLength();

                if (len < text.length()) {
                    if (text.charAt(len) == key) {
                        word.setMatchedLength(len + 1);
                        anyMatched = true;

                        // Check full match
                        if (word.getMatchedLength() == text.length()) {
                            eliminateWord(word);
                            // We need to break or continue?
                            // "When one word (man) and another (mankind)... man eliminated, mankind kept"
                            // If we typed 'n', 'man' is done. 'mankind' is at 'n'.
                            // We should process all compatible words.
                            // But since we modify the list (eliminate), we must be careful.
                            // We will remove it after the loop or use the fact that 'eliminate' removes it?
                            // No, we cannot modify list while iterating unless we use Iterator.
                            // But here we might modify.
                            // Let's use a "toRemove" list.
                        }
                    } else {
                        // "If wrong key... considered inconsistent" -> Reset
                        word.setMatchedLength(0);
                    }
                }
            }

            // Cleanup eliminated words
            activeWords.removeIf(w -> w.getMatchedLength() == w.getText().length());
        }
    }

    private void eliminateWord(WordEntity word) {
        int points = word.getText().length() * 10;
        score += points;
        if (listener != null) {
            listener.onScoreUpdated(score);
            listener.onWordEliminated(word, points);
        }
        // Check "Attack" logic? (Every 100 points)
        // That belongs in a higher level or here via listener
    }

    public List<WordEntity> getActiveWords() {
        return activeWords;
    }

    public double getCurrentWallWidth() {
        return currentWallWidth;
    }

    public long getScore() {
        return score;
    }
}
