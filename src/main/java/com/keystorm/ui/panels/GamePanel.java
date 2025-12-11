package com.keystorm.ui.panels;

import com.keystorm.core.GameConfig;
import com.keystorm.core.GameEngine;
import com.keystorm.core.GameListener;
import com.keystorm.core.model.User;
import com.keystorm.core.model.WordEntity;
import com.keystorm.net.NetworkManager;
import com.keystorm.net.Packet;
import com.keystorm.ui.WindowManager;

import javax.swing.*;
import java.awt.*;
import java.awt.event.KeyAdapter;
import java.awt.event.KeyEvent;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

public class GamePanel extends JPanel implements GameListener {
    private GameEngine engine;
    private JLabel scoreLabel;
    private JLabel statusLabel;
    private JLabel opponentStatusLabel;
    private Timer renderTimer;
    private Timer networkTimer;

    private User currentUser;
    private boolean isNetworked;
    private int myStatus = 0; // 0=在线, 1=已准备, 2=战斗中, 3=已结束
    private int opponentStatus = 0;

    public GamePanel(User user) {
        this.currentUser = user;
        this.isNetworked = NetworkManager.getInstance().isConnected();

        setLayout(null); // 使用绝对定位来放置单词
        setBackground(Color.DARK_GRAY);
        setFocusable(true);

        engine = new GameEngine();
        engine.setListener(this);

        setupHUD();
        setupInput();

        // 渲染循环 (60 FPS)
        renderTimer = new Timer(16, e -> repaint());

        if (isNetworked) {
            setupNetwork();
        }
    }

    private void setupNetwork() {
        // 处理接收到的数据包
        NetworkManager.getInstance().setCallbacks(this::handlePacket, status -> {
            // 处理连接丢失?
        });

        // Send updates every 1 second
        networkTimer = new Timer(1000, e -> sendUpdate());
        networkTimer.start();

        statusLabel.setText("已连接。按 'R' 键准备。");
    }

    public void initGame() {
        renderTimer.start();
        requestFocusInWindow();
        if (!isNetworked) {
            startGame(); // Solo mode starts immediately (or after keypress)
        }
    }

    private void startGame() {
        engine.start();
        myStatus = 2;
        statusLabel.setText("战斗开始!");
    }

    private void sendUpdate() {
        List<Packet.WordDTO> wordDTOs = new ArrayList<>();
        // Need to convert Words to DTOs
        // engine.getActiveWords() -> Packet.WordDTO
        synchronized (engine.getActiveWords()) {
            for (WordEntity w : engine.getActiveWords()) {
                wordDTOs.add(new Packet.WordDTO(w.getText(), w.getX(), w.getY()));
            }
        }

        int attack = 0; // TODO: Implement attack logic

        Packet p = new Packet(
                currentUser.getId(),
                myStatus,
                engine.getScore(),
                attack,
                wordDTOs,
                (int) engine.getCurrentWallWidth());
        NetworkManager.getInstance().sendPacket(p);
    }

    private void handlePacket(Packet p) {
        SwingUtilities.invokeLater(() -> {
            opponentStatus = p.getStatus();
            String oppStatusStr = "未知";
            if (opponentStatus == 0)
                oppStatusStr = "在线";
            if (opponentStatus == 1)
                oppStatusStr = "已准备";
            if (opponentStatus == 2)
                oppStatusStr = "战斗中";
            if (opponentStatus == 3)
                oppStatusStr = "已结束";

            opponentStatusLabel
                    .setText("对手: ID " + p.getUserId() + " | 分数: " + p.getScore() + " | 状态: " + oppStatusStr);

            // Handshake Logic
            if (myStatus == 1 && opponentStatus == 1) { // Both Ready
                startGame();
            }

            if (p.getStatus() == 3) {
                // Opponent Died
                JOptionPane.showMessageDialog(this, "你赢了! 对手已被击败。");
                engine.stop();
                com.keystorm.db.ScoreDao.addScore(currentUser.getId(), engine.getScore(), p.getUserId(), "胜利");
                WindowManager.getInstance().showLobby(currentUser);
            }

            if (p.getAttackFlag() == 1) {
                // Incoming Attack!
                // engine.spawnAttackWord();
            }
        });
    }

    private void setupHUD() {
        scoreLabel = new JLabel("分数: 0");
        scoreLabel.setForeground(Color.WHITE);
        scoreLabel.setFont(new Font("Arial", Font.BOLD, 20));
        scoreLabel.setBounds(20, 20, 200, 30);
        add(scoreLabel);

        statusLabel = new JLabel("按任意键开始");
        statusLabel.setForeground(Color.YELLOW);
        statusLabel.setFont(new Font("Arial", Font.BOLD, 14));
        statusLabel.setBounds(20, 50, 400, 20);
        add(statusLabel);

        opponentStatusLabel = new JLabel("对手: 离线");
        opponentStatusLabel.setForeground(Color.CYAN);
        opponentStatusLabel.setFont(new Font("Arial", Font.BOLD, 14));
        opponentStatusLabel.setBounds(20, 80, 400, 20);
        add(opponentStatusLabel);
    }

    private void setupInput() {
        addKeyListener(new KeyAdapter() {
            @Override
            public void keyTyped(KeyEvent e) {
                if (isNetworked && myStatus == 0 && (e.getKeyChar() == 'r' || e.getKeyChar() == 'R')) {
                    myStatus = 1;
                    statusLabel.setText("已准备! 等待对手...");
                    sendUpdate(); // Send ready signal immediately
                    return;
                }

                if (!isNetworked && !engine.isRunning()) { // Start solo
                    startGame();
                }

                if (engine.isRunning()) {
                    engine.processInput(e.getKeyChar());
                }
            }

            @Override
            public void keyPressed(KeyEvent e) {
                // Control input (e.g. Esc to pause)
            }
        });
    }

    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g);
        Graphics2D g2 = (Graphics2D) g;
        g2.setRenderingHint(java.awt.RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

        // Draw Wall
        g2.setColor(Color.RED);
        int wallY = (int) GameConfig.WALL_Y;
        int wallH = GameConfig.SCREEN_HEIGHT - wallY;

        // Wall width logic
        int wallW = (int) engine.getCurrentWallWidth();
        int startX = (getWidth() - wallW) / 2; // Center the wall
        g2.fillRect(startX, wallY, wallW, wallH);

        // Draw Words
        List<WordEntity> words = engine.getActiveWords();
        // Synchronization needed? getActiveWords returns synchronized list wrapper
        // usually,
        // but iterating it requires sync block on the list itself.
        synchronized (words) {
            for (WordEntity w : words) {
                drawWord(g2, w);
            }
        }
    }

    private void drawWord(Graphics2D g2, WordEntity w) {
        String text = w.getText();
        int matched = w.getMatchedLength();
        int x = (int) w.getX();
        int y = (int) w.getY();

        g2.setFont(new Font("Arial", Font.BOLD, 20));

        // Measure text
        FontMetrics fm = g2.getFontMetrics();

        // Draw matched part
        String matchedText = text.substring(0, matched);
        String remainingText = text.substring(matched);

        g2.setColor(Color.GREEN);
        g2.drawString(matchedText, x, y);

        int matchedWidth = fm.stringWidth(matchedText);

        g2.setColor(Color.WHITE);
        g2.drawString(remainingText, x + matchedWidth, y);
    }

    // --- GameListener Methods ---

    @Override
    public void onScoreUpdated(long score) {
        SwingUtilities.invokeLater(() -> scoreLabel.setText("分数: " + score));
    }

    @Override
    public void onGameOver(long finalScore) {
        SwingUtilities.invokeLater(() -> {
            renderTimer.stop();
            JOptionPane.showMessageDialog(this, "游戏结束! 最终得分: " + finalScore);
            com.keystorm.db.ScoreDao.addScore(currentUser.getId(), finalScore, "单人练习", "失败");
            WindowManager.getInstance().showLobby(currentUser);
        });
    }

    @Override
    public void onWordEliminated(WordEntity word, int points) {
        // Optional: Play sound or particle effect
    }

    @Override
    public void onWallDamaged(int currentWallHealth) {
        // Redraw will handle visual update
    }

    @Override
    public void onGameStateChanged(String state) {
        SwingUtilities.invokeLater(() -> statusLabel.setText("状态: " + state));
    }
}
