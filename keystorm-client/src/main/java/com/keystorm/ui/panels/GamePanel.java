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
import java.awt.geom.AffineTransform;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

/**
 * 游戏核心面板
 * 负责渲染游戏画面、处理用户输入，并与 GameEngine 交互。
 * 移除了所有本地数据库操作逻辑，战绩持久化由服务端统筹。
 */
public class GamePanel extends JPanel implements GameListener {
    private GameEngine engine;
    private JLabel scoreLabel;
    private JLabel statusLabel;
    private JLabel opponentStatusLabel;
    private JButton readyButton;
    private Timer renderTimer;
    private Timer networkTimer;

    private User currentUser;
    private boolean isNetworked;
    private int myStatus = 0; // 0=在线, 1=已准备, 2=战斗中, 3=已结束
    private int opponentStatus = 0;
    private final List<VisualEffect> effects = new ArrayList<>();

    private static class VisualEffect {
        float x, y;
        String text;
        int life = 60;
        Color color;
        boolean isCentered = false;

        VisualEffect(float x, float y, String text, Color color) {
            this(x, y, text, color, false);
        }

        VisualEffect(float x, float y, String text, Color color, boolean isCentered) {
            this.x = x;
            this.y = y;
            this.text = text;
            this.color = color;
            this.isCentered = isCentered;
        }

        boolean update() {
            y -= 1.0f;
            life--;
            return life > 0;
        }

        void draw(Graphics2D g2) {
            int alpha = (int) (life / 60.0 * 255);
            g2.setColor(new Color(color.getRed(), color.getGreen(), color.getBlue(), alpha));
            g2.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 24));

            if (isCentered) {
                FontMetrics fm = g2.getFontMetrics();
                int w = fm.stringWidth(text);
                g2.drawString(text, x - w / 2, y);
            } else {
                g2.drawString(text, x, y);
            }
        }
    }

    public GamePanel(User user, boolean isSolo) {
        this.currentUser = user;
        this.isNetworked = !isSolo && NetworkManager.getInstance().isConnected();

        setLayout(null);
        setBackground(Color.DARK_GRAY);
        setFocusable(true);

        engine = new GameEngine();
        engine.setListener(this);

        setupHUD();
        setupInput();

        renderTimer = new Timer(16, e -> repaint());

        if (isNetworked) {
            setupNetwork();
        }
    }

    private void setupNetwork() {
        NetworkManager.getInstance().setCallbacks(this::handlePacket, status -> {
            // 连接状态变更处理
        });

        // 提高同步频率，改善对方画面的流畅度
        networkTimer = new Timer(100, e -> sendUpdate());
        networkTimer.start();

        statusLabel.setText("已连接。按 'R' 键准备对战。");
        readyButton.setVisible(true);
    }

    // ... (keep readyUp, initGame, startGame, sendUpdate unchanged)

    // [新增] 对手状态镜像数据
    private List<Packet.WordDTO> opponentWords = new ArrayList<>();
    private int opponentWallHealth = GameConfig.SCREEN_WIDTH; // Default full
    private static final int MINI_SCALE = 4; // 缩小比例
    private static final int MINI_W = GameConfig.SCREEN_WIDTH / MINI_SCALE;
    private static final int MINI_H = GameConfig.SCREEN_HEIGHT / MINI_SCALE;
    private static final int MINI_PADDING = 20;

    private void updateOpponentSimulation() {
        if (opponentWords == null || opponentWords.isEmpty())
            return;

        double speed = GameConfig.calculateBaseSpeed();
        for (Packet.WordDTO w : opponentWords) {
            w.setY(w.getY() + speed);
        }
    }

    private void readyUp() {
        if (myStatus == 0) {
            myStatus = 1;
            statusLabel.setText("已发送准备信号，等待对手...");
            readyButton.setEnabled(false);
            readyButton.setText("等待中...");

            // 发送明确的 READY 数据包
            Packet p = new Packet();
            p.setType(Packet.Type.READY);
            p.setUserId(currentUser.getId());
            NetworkManager.getInstance().sendPacket(p);
        }
    }

    public void initGame() {
        renderTimer.start();
        requestFocusInWindow();
        if (!isNetworked) {
            startGame();
        }
    }

    private void startGame() {
        myStatus = 2;
        engine.setNetworkMode(isNetworked);
        engine.start();
        readyButton.setVisible(false);
        statusLabel.setText("开始战斗!");
    }

    private void sendUpdate() {
        if (!isNetworked)
            return;

        List<Packet.WordDTO> wordDTOs = new ArrayList<>();
        synchronized (engine.getActiveWords()) {
            for (WordEntity w : engine.getActiveWords()) {
                wordDTOs.add(new Packet.WordDTO(w.getText(), w.getX(), w.getY()));
            }
        }

        Packet p = new Packet();
        p.setType(Packet.Type.GAME_DATA);
        p.setUserId(currentUser.getId());
        p.setStatus(myStatus);
        p.setScore(engine.getScore());
        p.setWords(wordDTOs);
        p.setWallHealth((int) engine.getCurrentWallWidth());

        NetworkManager.getInstance().sendPacket(p);
    }

    private void handlePacket(Packet p) {
        SwingUtilities.invokeLater(() -> {
            if (p == null)
                return;

            // 处理对战逻辑
            if (p.getType() == Packet.Type.GAME_DATA) {
                // 更新对手状态信息
                int newStatus = p.getStatus();
                if (newStatus > 1) { // 2=战斗中, 3=已结束
                    opponentStatus = newStatus;
                    updateOpponentStatusUI(p);
                }

                // 同步对手的游戏画面数据
                if (p.getWords() != null) {
                    opponentWords = p.getWords();
                }
                opponentWallHealth = p.getWallHealth();

                // 如果第一次收到包，且带有 stats，也需要更新一次 UI
                if (p.getOpponentStats() != null) {
                    updateOpponentStatusUI(p);
                }
            }

            if (p.getType() == Packet.Type.READY) {
                opponentStatus = 1;
                opponentStatusLabel.setText("对手: " + p.getUserId() + " | 状态: 已准备 (等待开场)");
            }

            // 响应服务端强制开场指令
            if (p.getType() == Packet.Type.MATCH_START) {
                if (myStatus < 2) { // 只有还没开始时才强制开始
                    startGame();
                }
            }

            if (p.getType() == Packet.Type.SURRENDER) {
                // 对手投降，我方胜利，或者服务端通知我也结束
                if (myStatus <= 2) {
                    if (engine != null)
                        engine.stop();
                    statusLabel.setText("对方已投降！你赢了！");
                    statusLabel.setForeground(Color.GREEN);
                    opponentStatusLabel.setText("对手: " + p.getUserId() + " | 状态: 已投降");

                    JOptionPane.showMessageDialog(GamePanel.this,
                            "对方已投降！恭喜获得胜利！\n点击确定返回大厅。",
                            "胜利通知", JOptionPane.INFORMATION_MESSAGE);

                    cleanupAndExit();
                }
            }

            if (p.getType() == Packet.Type.ATTACK_EVENT) {
                // 我方发起攻击
                synchronized (effects) {
                    effects.add(new VisualEffect(getWidth() / 2.0f, getHeight() / 2.0f, "发起进攻! +" + p.getStatus(),
                            Color.CYAN, true));
                }
            }

            if (p.getType() == Packet.Type.WORD_SPAWN) {
                if (p.getWords() != null) {
                    if (p.getAttackFlag() == 1) {
                        // 受到攻击
                        synchronized (effects) {
                            effects.add(
                                    new VisualEffect(getWidth() / 2.0f, getHeight() / 2.0f, "⚠ 受到攻击! ⚠", Color.RED,
                                            true));
                        }
                    }
                    for (Packet.WordDTO w : p.getWords()) {
                        engine.addRemoteWord(w.getText(), w.getX(), w.getY());
                    }
                }
            }
        });
    }

    private void setupHUD() {
        scoreLabel = new JLabel("分数: 0");
        scoreLabel.setForeground(Color.WHITE);
        scoreLabel.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 20));
        scoreLabel.setBounds(20, 20, 200, 30);
        add(scoreLabel);

        statusLabel = new JLabel("准备中...");
        statusLabel.setForeground(Color.YELLOW);
        statusLabel.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 14));
        statusLabel.setBounds(20, 50, 400, 20);
        add(statusLabel);

        opponentStatusLabel = new JLabel(isNetworked ? "对手: 等待连接..." : "单人模式 (不计分)");
        opponentStatusLabel.setForeground(Color.CYAN);
        opponentStatusLabel.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 14));
        opponentStatusLabel.setBounds(20, 80, 500, 20); // 稍微加宽以显示战绩
        add(opponentStatusLabel);

        readyButton = new JButton("准备就绪");
        readyButton.setBounds(20, 110, 120, 30);
        readyButton.setVisible(false);
        readyButton.addActionListener(e -> {
            readyUp();
            requestFocusInWindow();
        });
        add(readyButton);

        // 投降/退出按钮
        String btnText = isNetworked ? "投降" : "退出";
        JButton surrenderBtn = new JButton(btnText);
        surrenderBtn.setBounds(880, 20, 100, 30);
        surrenderBtn.setBackground(new Color(139, 0, 0));
        surrenderBtn.setForeground(Color.WHITE);
        surrenderBtn.setFocusable(false); // 避免抢夺键盘焦点
        surrenderBtn.addActionListener(e -> trySurrender());
        add(surrenderBtn);
    }

    private void setupInput() {
        addKeyListener(new KeyAdapter() {
            @Override
            public void keyTyped(KeyEvent e) {
                if (isNetworked && myStatus == 0 && (e.getKeyChar() == 'r' || e.getKeyChar() == 'R')) {
                    readyUp();
                    return;
                }
                if (!isNetworked && myStatus == 0) {
                    startGame();
                }
                if (engine.isRunning()) {
                    engine.processInput(e.getKeyChar());
                }
            }

            @Override
            public void keyPressed(KeyEvent e) {
                if (e.getKeyCode() == KeyEvent.VK_ESCAPE && myStatus <= 2) { // 2=Battle, 1=Ready, 0=Waiting
                    trySurrender();
                }
            }
        });
    }

    // s投降逻辑
    private void trySurrender() {
        if (!isNetworked) {
            // 单人模式：显示胜利并退出
            if (engine != null)
                engine.stop();
            long score = engine != null ? engine.getScore() : 0;
            JOptionPane.showMessageDialog(this, "练习结束！\n最终得分: " + score, "胜利", JOptionPane.INFORMATION_MESSAGE);
            cleanupAndExit();
            return;
        }

        if (myStatus <= 2) { // 准备阶段(0,1) 或 战斗中(2) 均可投降
            int confirm = JOptionPane.showConfirmDialog(this, "确定要投降/退出吗？",
                    "确认", JOptionPane.YES_NO_OPTION);
            if (confirm == JOptionPane.YES_OPTION) {
                // 发送投降包
                Packet p = new Packet();
                p.setType(Packet.Type.SURRENDER);
                p.setUserId(currentUser.getId());
                NetworkManager.getInstance().sendPacket(p);

                // 本地判定为负并结束
                onGameOver(engine != null ? engine.getScore() : 0);
            }
        }
    }

    // [重构] 提取公共清理逻辑
    private void cleanupAndExit() {
        renderTimer.stop();
        if (networkTimer != null)
            networkTimer.stop();

        myStatus = 3; // Ended
        sendUpdate(); // 发送最后一次更新以让服务器保存分数
        WindowManager.getInstance().showLobby(currentUser);
    }

    private void updateOpponentStatusUI(Packet p) {
        String oppStatusStr = (opponentStatus == 3) ? "已阵亡" : (opponentStatus == 2 ? "战斗中" : "未准备");
        if (opponentStatus == 1)
            oppStatusStr = "已准备";

        String statsInfo = "";
        if (p.getOpponentStats() != null) {
            statsInfo = " | " + p.getOpponentStats();
        }

        opponentStatusLabel
                .setText("对手: " + p.getUserId() + " | 分数: " + p.getScore() + " | 状态: " + oppStatusStr + statsInfo);

        // [Fix] 立即将状态置为3，防止因网络包连续到达导致重复弹窗
        if (opponentStatus == 3 && myStatus == 2) {
            myStatus = 3; // 立即标记为已结束

            statusLabel.setText("对方已阵亡！你赢了！");
            statusLabel.setForeground(Color.GREEN);

            // Pop up victory dialog and exit
            if (engine != null)
                engine.stop();
            JOptionPane.showMessageDialog(this, "恭喜！对方已阵亡，你赢了！\n你的分数: " + engine.getScore(), "胜利",
                    JOptionPane.INFORMATION_MESSAGE);
            cleanupAndExit();
        }
    }

    private void drawShortcuts(Graphics2D g2) {
        g2.setColor(new Color(255, 255, 255, 150));
        g2.setFont(new Font("Monospaced", Font.BOLD, 14));
        int x = getWidth() - 220;
        int y = 60;
        g2.drawString("快捷键指南:", x, y);
        g2.drawString("[ESC] 投降/退出", x, y + 20);
        g2.drawString("[R]   准备 (仅大厅)", x, y + 40);
        g2.drawString("直接打字消除单词", x, y + 60);
    }

    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g);

        // 每帧更新本地模拟，实现平滑移动
        updateOpponentSimulation();

        Graphics2D g2 = (Graphics2D) g;
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

        // 1. 绘制主要游戏画面 (自己)
        g2.setColor(Color.RED);
        int wallY = (int) GameConfig.WALL_Y;
        int wallH = GameConfig.SCREEN_HEIGHT - wallY;
        int wallW = (int) engine.getCurrentWallWidth();
        int startX = (getWidth() - wallW) / 2;
        g2.fillRect(startX, wallY, wallW, wallH);

        List<WordEntity> words = engine.getActiveWords();
        synchronized (words) {
            for (WordEntity w : words) {
                drawWord(g2, w);
            }
        }

        synchronized (effects) {
            Iterator<VisualEffect> it = effects.iterator();
            while (it.hasNext()) {
                VisualEffect effect = it.next();
                if (effect.update())
                    effect.draw(g2);
                else
                    it.remove();
            }
        }

        // [新增] 绘制快捷键提示
        drawShortcuts(g2);

        // [新增] 绘制对手小地图 (PiP)
        if (isNetworked && opponentStatus >= 2) {
            drawOpponentView(g2);
        }
    }

    private void drawOpponentView(Graphics2D g2) {
        // 计算小窗口位置 (右下角)
        int x = getWidth() - MINI_W - MINI_PADDING;
        int y = getHeight() - MINI_H - MINI_PADDING;

        // 保存原始变换
        AffineTransform originalTransform = g2.getTransform();

        // 绘制边框和背景
        g2.setColor(new Color(0, 0, 0, 200));
        g2.fillRect(x, y, MINI_W, MINI_H);
        g2.setColor(Color.WHITE);
        g2.setStroke(new BasicStroke(2));
        g2.drawRect(x, y, MINI_W, MINI_H);

        // 标题
        g2.setFont(new Font("SansSerif", Font.PLAIN, 10));
        g2.drawString("对手视角", x + 5, y + 15);

        // 设置裁剪区域，防止溢出
        Shape originalClip = g2.getClip();
        g2.setClip(x, y, MINI_W, MINI_H);

        // 变换坐标系到小窗口内
        g2.translate(x, y);
        g2.scale(1.0 / MINI_SCALE, 1.0 / MINI_SCALE);

        // 绘制对手内容 (缩放后的)
        // 1. Wall
        g2.setColor(new Color(200, 50, 50)); // 暗红色
        int wallY = (int) GameConfig.WALL_Y;
        int wallHLocal = GameConfig.SCREEN_HEIGHT - wallY;
        int wallWLocal = opponentWallHealth;
        int startXLocal = (GameConfig.SCREEN_WIDTH - wallWLocal) / 2;
        g2.fillRect(startXLocal, wallY, wallWLocal, wallHLocal);

        // 2. Words
        g2.setColor(Color.LIGHT_GRAY);
        g2.setFont(new Font(Font.SANS_SERIF, Font.PLAIN, 20)); // Keep original font size, it will be scaled
        if (opponentWords != null) {
            for (Packet.WordDTO w : opponentWords) {
                g2.drawString(w.getText(), (int) w.getX(), (int) w.getY());
            }
        }

        // 恢复上下文
        g2.setTransform(originalTransform);
        g2.setClip(originalClip);
    }

    private void drawWord(Graphics2D g2, WordEntity w) {
        String text = w.getText();
        int matched = w.getMatchedLength();
        int x = (int) w.getX();
        int y = (int) w.getY();
        g2.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 20));
        FontMetrics fm = g2.getFontMetrics();

        String matchedText = text.substring(0, matched);
        String remainingText = text.substring(matched);

        g2.setColor(Color.GREEN);
        g2.drawString(matchedText, x, y);
        g2.setColor(Color.WHITE);
        g2.drawString(remainingText, x + fm.stringWidth(matchedText), y);
    }

    @Override
    public void onScoreUpdated(long score) {
        SwingUtilities.invokeLater(() -> scoreLabel.setText("分数: " + score));
    }

    @Override
    public void onGameOver(long finalScore) {
        // [核心修复] 先发送结束包，再弹窗，避免对话框阻塞网络线程导致对手收不到胜利通知
        if (isNetworked) {
            myStatus = 3; // Ended
            sendUpdate();
        }

        SwingUtilities.invokeLater(() -> {
            JOptionPane.showMessageDialog(this, "游戏结束! 得分: " + finalScore + "\n战绩已自动同步至云端。");
            cleanupAndExit();
        });
    }

    @Override
    public void onWordEliminated(WordEntity word, int points) {
        synchronized (effects) {
            effects.add(new VisualEffect((float) word.getX(), (float) word.getY(), "+" + points, Color.YELLOW));
        }
    }

    @Override
    public void onWallDamaged(int currentWallHealth) {
    }

    @Override
    public void onGameStateChanged(String state) {
        SwingUtilities.invokeLater(() -> statusLabel.setText("状态: " + state));
    }
}
