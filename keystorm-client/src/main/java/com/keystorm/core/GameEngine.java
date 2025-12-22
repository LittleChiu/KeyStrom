package com.keystorm.core;

import com.keystorm.core.model.WordEntity;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Iterator;
import java.util.List;
import lombok.Getter;
import lombok.Setter;

@Getter
public class GameEngine {
    private List<WordEntity> activeWords;
    private WordGenerator wordGenerator;
    private long score;
    private boolean isRunning;
    @Setter
    private GameListener listener;

    // 线程管理对象
    private Thread gameLoopThread;
    private Thread spawnThread;

    // State
    private double currentWallWidth; // 墙壁宽度
    @Setter
    private boolean isNetworkMode = false;
    private long gameStartTime;

    public GameEngine() {
        this.activeWords = Collections.synchronizedList(new ArrayList<>());
        this.wordGenerator = new WordGenerator();
    }

    public synchronized void start() {
        if (isRunning)
            return;
        isRunning = true;
        score = 0;
        currentWallWidth = GameConfig.SCREEN_WIDTH; // 重置墙壁宽度
        activeWords.clear();
        gameStartTime = System.currentTimeMillis();

        // 通知状态变更到监听器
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

    private void spawnLoop() {
        while (isRunning) {
            try {
                if (isNetworkMode) {
                    // 网络模式下，单词由服务端从下发，本地不生成
                    Thread.sleep(1000);
                    continue;
                }
                // 根据配置的生成间隔进行等待
                Thread.sleep(GameConfig.WORD_SPAWN_INTERVAL_MS);

                if (!isRunning)
                    break;

                int count;
                // 前1000分只生成单个单词，降低难度
                if (score < 1000) {
                    count = 1;
                } else {
                    count = GameConfig.WORDS_PER_SPAWN_MIN
                            + (int) (Math.random()
                                    * (GameConfig.WORDS_PER_SPAWN_MAX - GameConfig.WORDS_PER_SPAWN_MIN + 1));
                }

                // 尝试生成无重叠的单词
                for (int i = 0; i < count; i++) {
                    WordEntity word = wordGenerator.generateWord();
                    if (word != null) {
                        if (adjustPositionToAvoidCollision(word)) {
                            activeWords.add(word);
                        }
                    }
                }
            } catch (InterruptedException e) {
                break;
            }
        }
    }

    // 尝试调整位置以避免重叠，尝试失败则返回 false
    private boolean adjustPositionToAvoidCollision(WordEntity newWord) {
        int maxRetries = 15;
        // 增大估算宽度 (24px per char) 和 Padding
        int estimatedWidth = newWord.getText().length() * 24;

        synchronized (activeWords) {
            for (int attempt = 0; attempt < maxRetries; attempt++) {
                boolean collision = false;
                // 检查与现有单词的碰撞
                for (WordEntity other : activeWords) {
                    // 只检查屏幕上方的单词; 增加判定范围，避免视觉上虽然已经落下但依然感觉拥挤
                    if (other.getY() > 200)
                        continue;

                    int otherWidth = other.getText().length() * 24;

                    // 检查水平投影是否重叠
                    if (isOverlapping(newWord.getX(), estimatedWidth, other.getX(), otherWidth)) {
                        collision = true;
                        break;
                    }
                }

                if (!collision)
                    return true; // 找到有效位置

                // 碰撞了 随机重置 X 坐标再试
                double minX = 20;
                double maxX = GameConfig.SCREEN_WIDTH - estimatedWidth - 20;
                if (maxX > minX) {
                    double newX = minX + Math.random() * (maxX - minX);
                    newWord.setX(newX);
                } else {
                    return true;
                }
            }
        }
        return false;
    }

    private boolean isOverlapping(double x1, int w1, double x2, int w2) {
        // 增大 Padding
        int padding = 50;
        return x1 < x2 + w2 + padding && x1 + w1 + padding > x2;
    }

    private void gameLoop() {
        while (isRunning) {
            long startTime = System.currentTimeMillis();

            update();

            long elapsed = System.currentTimeMillis() - startTime;
            long wait = 16 - elapsed; // 目标帧率为 60 FPS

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
        // 计算当前速度倍率
        long elapsed = System.currentTimeMillis() - gameStartTime;
        double currentMultiplier = GameConfig.calculateDynamicSpeed(elapsed);

        // 使用迭代器安全地遍历并移除到达底部的单词
        synchronized (activeWords) {
            Iterator<WordEntity> it = activeWords.iterator();
            while (it.hasNext()) {
                WordEntity w = it.next();
                // 应用动态速度倍率
                w.setY(w.getY() + w.getSpeed() * currentMultiplier);

                // 检查单词是否撞击城墙
                if (w.getY() + 20 >= GameConfig.WALL_Y) { // 假设单词高度为 20
                    // 单词击中城墙，造成伤害并移除
                    handleWallCollision(w);
                    it.remove();
                }
            }
        }

        if (currentWallWidth <= 0) {
            gameOver();
        }
    }

    private void handleWallCollision(WordEntity word) {
        // 粗略估算单词宽度并扣除城墙血量
        double wordWidth = word.getText().length() * 10;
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
            for (WordEntity word : activeWords) {
                String text = word.getText();
                int len = word.getMatchedLength();

                if (len < text.length()) {
                    if (text.charAt(len) == key) {
                        word.setMatchedLength(len + 1);

                        // Check full match
                        if (word.getMatchedLength() == text.length()) {
                            eliminateWord(word);
                            // 说明：此处不直接 return，以支持一次按键匹配多个具有相同前缀的单词
                        }
                    } else {
                        // 键入不匹配，将该单词的进度重置
                        word.setMatchedLength(0);
                    }
                }
            }

            // 清理所有已完全匹配并标记为移除的单词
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
        // 攻击逻辑预留，例如每获得 100 分发起一次攻击
    }

    public void addRemoteWord(String text, double x, double y) {
        if (!isRunning)
            return;
        WordEntity word = new WordEntity(text, x, y, 1.0); // 速度统一由本地配置控制或服务端直接传
        activeWords.add(word);
    }
}
