package com.keystorm.ui.panels;

import com.keystorm.net.NetworkManager;
import com.keystorm.net.Packet;
import com.keystorm.ui.WindowManager;
import com.keystorm.core.model.User;
import com.keystorm.util.NetworkUtils;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.awt.geom.RoundRectangle2D;

/**
 * 竞技大厅面板
 * 已彻底移除本地数据库操作。用户档案信息及战绩同步全量通过服务端接口实现。
 */
public class LobbyPanel extends JPanel {
    private JTextArea statusArea;
    private JTextField usernameField;
    private JButton connectBtn;
    private JButton matchBtn;
    private JButton cancelMatchBtn;
    private JButton createRoomBtn;
    private JButton joinRoomBtn;

    // 颜色主题 (与 LoginPanel 保持一致)
    private static final Color BG_COLOR_1 = new Color(20, 20, 30);
    private static final Color BG_COLOR_2 = new Color(40, 40, 60);
    private static final Color PANEL_BG = new Color(0, 0, 0, 100);
    private static final Color ACCENT_COLOR = new Color(0, 255, 200);
    private static final Color TEXT_COLOR = Color.WHITE;
    private static final Color FIELD_BG = new Color(255, 255, 255, 20);

    public LobbyPanel() {
        setLayout(new BorderLayout());
        setBackground(BG_COLOR_1);
        setupUI();
        setupCallbacks();
    }

    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g);
        Graphics2D g2 = (Graphics2D) g;
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        GradientPaint gp = new GradientPaint(0, 0, BG_COLOR_1, 0, getHeight(), BG_COLOR_2);
        g2.setPaint(gp);
        g2.fillRect(0, 0, getWidth(), getHeight());

        g2.setColor(new Color(255, 255, 255, 5));
        g2.fillOval(getWidth() - 300, -100, 500, 500);
        g2.drawLine(0, 80, getWidth(), 80); // Divider line
    }

    private void setupCallbacks() {
        // 设置网络回调
        NetworkManager.getInstance().setCallbacks(
                packet -> {
                    if (packet.getType() == com.keystorm.net.Packet.Type.MATCH_FOUND) {
                        SwingUtilities.invokeLater(() -> {
                            appendLog("匹配成功！对手 ID: " + packet.getUserId());
                            appendLog("准备进入游戏...");
                            Timer t = new Timer(1500, e -> WindowManager.getInstance()
                                    .startGame(WindowManager.getInstance().getCurrentUser(), false));
                            t.setRepeats(false);
                            t.start();
                        });
                    } else if (packet.getType() == com.keystorm.net.Packet.Type.LEADERBOARD_RES) {
                        SwingUtilities.invokeLater(() -> {
                            JOptionPane.showMessageDialog(this,
                                    "--- 全球排行榜 ---\n" + packet.getUserId(),
                                    "排行榜", JOptionPane.INFORMATION_MESSAGE);
                        });
                    } else if (packet.getType() == com.keystorm.net.Packet.Type.ROOM_CREATED) {
                        SwingUtilities.invokeLater(() -> {
                            String roomId = packet.getRoomId();
                            appendLog("房间创建成功! ID: " + roomId);

                            // 更新按钮状态允许取消
                            createRoomBtn.setText("取消房间 (" + roomId + ")");
                            createRoomBtn.setBackground(new Color(200, 50, 50));
                            createRoomBtn.setEnabled(true);

                            JTextArea ta = new JTextArea("房间号: " + roomId + "\n把此ID告诉朋友即可加入。\n等待对手加入...");
                            ta.setEditable(false);
                            JOptionPane.showMessageDialog(this, ta, "房间已创建", JOptionPane.INFORMATION_MESSAGE);
                        });
                    } else if (packet.getType() == com.keystorm.net.Packet.Type.JOIN_FAILED) {
                        SwingUtilities.invokeLater(() -> {
                            appendLog("加入房间失败: " + packet.getRoomId());
                            JOptionPane.showMessageDialog(this, "加入失败: " + packet.getRoomId(), "错误",
                                    JOptionPane.ERROR_MESSAGE);
                        });
                    } else if (packet.getType() == com.keystorm.net.Packet.Type.HISTORY_RES) {
                        // 如果当前显示的是历史面板，则更新它
                        appendLog("Received history data.");
                    }
                },
                status -> SwingUtilities.invokeLater(() -> {
                    appendLog(status);
                    // 核心修复：如果连接断开或失败，恢复“连接”按钮为可用状态
                    if (status.contains("失败") || status.contains("断开")) {
                        updateButtonStates(false);
                    }
                }));
    }

    private void appendLog(String msg) {
        if (statusArea != null) {
            statusArea.append(msg + "\n");
            statusArea.setCaretPosition(statusArea.getDocument().getLength());
        }
    }

    private void updateButtonStates(boolean connected) {
        if (connectBtn != null)
            connectBtn.setEnabled(!connected);
        if (matchBtn != null) {
            matchBtn.setEnabled(connected);
            matchBtn.setText("开始匹配");
        }
        if (cancelMatchBtn != null)
            cancelMatchBtn.setVisible(false);
        if (createRoomBtn != null) {
            createRoomBtn.setEnabled(connected);
            createRoomBtn.setText("创建房间");
            createRoomBtn.setBackground(new Color(150, 100, 255));
        }
        if (joinRoomBtn != null)
            joinRoomBtn.setEnabled(connected);
    }

    private void setupUI() {
        // 顶部页眉
        JPanel headerPanel = new JPanel(new GridLayout(2, 1));
        headerPanel.setOpaque(false);
        headerPanel.setBorder(BorderFactory.createEmptyBorder(15, 0, 15, 0));

        JLabel titleLabel = new JLabel("键盘风暴", SwingConstants.CENTER);
        titleLabel.setFont(new Font("Impact", Font.PLAIN, 40));
        titleLabel.setForeground(ACCENT_COLOR);

//        JLabel subtitleLabel = new JLabel("6", SwingConstants.CENTER);
//        subtitleLabel.setFont(new Font("SansSerif", Font.PLAIN, 14));
//        subtitleLabel.setForeground(new Color(200, 200, 200));

        headerPanel.add(titleLabel);
//        headerPanel.add(subtitleLabel);
        add(headerPanel, BorderLayout.NORTH);

        // 中部核心逻辑区
        JPanel bodyPanel = new JPanel(new GridBagLayout());
        bodyPanel.setOpaque(false);
        bodyPanel.setBorder(BorderFactory.createEmptyBorder(20, 40, 20, 40));
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.fill = GridBagConstraints.BOTH;
        gbc.weighty = 1.0;
        gbc.insets = new Insets(0, 10, 0, 10);

        // 左侧：档案管理 (Card Style)
        JPanel leftPanel = createCardPanel("用户档案");
        GridBagConstraints lgbc = new GridBagConstraints();
        lgbc.insets = new Insets(10, 10, 10, 10);
        lgbc.fill = GridBagConstraints.HORIZONTAL;
        lgbc.gridx = 0;
        lgbc.gridy = 0;

        leftPanel.add(createLabel("当前用户:"), lgbc);

        // 获取当前用户（从 LoginPanel 传入）
        // 在构造时不要调用 WindowManager.getInstance()，因为它可能还在初始化中导致死循环
        String currentUserName = "访客";
        // 实际用户名会在 resetState() 中更新

        usernameField = createStyledTextField(currentUserName);
        usernameField.setEditable(false);
        usernameField.setHorizontalAlignment(JTextField.CENTER);
        lgbc.gridy = 1;
        leftPanel.add(usernameField, lgbc);

        JButton historyBtn = createStyledButton("历史战绩", new Color(100, 100, 200));
        historyBtn.addActionListener(e -> {
            User u = WindowManager.getInstance().getCurrentUser();
            if (u != null)
                WindowManager.getInstance().showHistory(u);
        });
        lgbc.gridy = 2;
        lgbc.insets = new Insets(30, 10, 10, 10);
        leftPanel.add(historyBtn, lgbc);

        gbc.gridx = 0;
        gbc.weightx = 0.4;
        bodyPanel.add(leftPanel, gbc);

        // 右侧：游戏控制
        JPanel rightPanel = createCardPanel("战斗控制");
        GridBagConstraints rgbc = new GridBagConstraints();
        rgbc.insets = new Insets(10, 20, 10, 20);
        rgbc.fill = GridBagConstraints.HORIZONTAL;
        rgbc.gridx = 0;
        rgbc.gridy = 0;

        JButton soloBtn = createStyledButton("单人练习", new Color(100, 150, 100));
        soloBtn.addActionListener(e -> {
            String name = usernameField.getText().trim();
            User user = new User(name, "127.0.0.1");
            user.setUsername(name); // Explicitly set username
            WindowManager.getInstance().setCurrentUser(user);
            // Don't close network, just unhook callbacks so Lobby doesn't react while
            // playing Solo
            NetworkManager.getInstance().setCallbacks(null, null);
            WindowManager.getInstance().startGame(user, true);
        });
        rightPanel.add(soloBtn, rgbc);

        // Server Controls
        JTextField ipField = createStyledTextField("127.0.0.1");

        matchBtn = createStyledButton("寻找匹配", new Color(200, 50, 50));
        cancelMatchBtn = createStyledButton("取消", Color.GRAY);
        cancelMatchBtn.setVisible(false);
        JButton leaderboardBtn = createStyledButton("排行榜", new Color(200, 150, 0));
        createRoomBtn = createStyledButton("创建房间", new Color(150, 100, 255));
        joinRoomBtn = createStyledButton("加入房间", new Color(100, 150, 255));

        // Disable match initially if not connected, but usually we come from login so
        // connected
        boolean isConnected = NetworkManager.getInstance().isConnected();
        matchBtn.setEnabled(isConnected);
        createRoomBtn.setEnabled(isConnected);
        joinRoomBtn.setEnabled(isConnected);

        matchBtn.addActionListener(e -> {
            String name = usernameField.getText().trim();
            Packet p = new Packet();
            p.setType(Packet.Type.MATCH_REQUEST);
            p.setUserId(name);
            NetworkManager.getInstance().sendPacket(p);
            appendLog("[系统] 正在寻找对手...");
            matchBtn.setEnabled(false);
            matchBtn.setText("搜索中...");
            cancelMatchBtn.setVisible(true);
            createRoomBtn.setEnabled(false); // 匹配中不能创建
            joinRoomBtn.setEnabled(false);
        });

        cancelMatchBtn.addActionListener(e -> {
            Packet p = new Packet();
            p.setType(Packet.Type.MATCH_CANCEL);
            NetworkManager.getInstance().sendPacket(p);
            appendLog("[系统] 匹配已取消。");
            matchBtn.setEnabled(true);
            matchBtn.setText("寻找匹配");
            cancelMatchBtn.setVisible(false);
            createRoomBtn.setEnabled(true);
            joinRoomBtn.setEnabled(true);
        });

        leaderboardBtn.addActionListener(e -> {
            Packet p = new Packet();
            p.setType(Packet.Type.LEADERBOARD_REQ);
            NetworkManager.getInstance().sendPacket(p);
            appendLog("[系统] 正在获取排行榜...");
        });

        createRoomBtn.addActionListener(e -> {
            if (createRoomBtn.getText().contains("创建")) {
                Packet p = new Packet();
                p.setType(Packet.Type.CREATE_ROOM);
                NetworkManager.getInstance().sendPacket(p);
                appendLog("[系统] 正在创建房间...");
                createRoomBtn.setEnabled(false);
                matchBtn.setEnabled(false);
                joinRoomBtn.setEnabled(false);
            } else {
                // 取消房间
                Packet p = new Packet();
                p.setType(Packet.Type.MATCH_CANCEL);
                NetworkManager.getInstance().sendPacket(p);
                appendLog("[系统] 房间已销毁。");
                createRoomBtn.setText("创建房间");
                createRoomBtn.setBackground(new Color(150, 100, 255));
                createRoomBtn.setEnabled(true);
                matchBtn.setEnabled(true);
                joinRoomBtn.setEnabled(true);
            }
        });

        joinRoomBtn.addActionListener(e -> {
            String roomId = JOptionPane.showInputDialog(this, "请输入4位房间号:", "加入房间", JOptionPane.QUESTION_MESSAGE);
            if (roomId != null && !roomId.trim().isEmpty()) {
                Packet p = new Packet();
                p.setType(Packet.Type.JOIN_ROOM);
                p.setRoomId(roomId.trim().toUpperCase());
                NetworkManager.getInstance().sendPacket(p);
                appendLog("[系统] 正在加入房间: " + roomId.toUpperCase() + "...");
            }
        });

        rgbc.gridy = 1;
        rgbc.insets = new Insets(20, 20, 5, 20);
        rightPanel.add(new JSeparator(), rgbc);

        rgbc.gridy = 2;
        rgbc.insets = new Insets(5, 20, 5, 20);
        rightPanel.add(createLabel("全球匹配:"), rgbc);

        rgbc.gridy = 3;
        rightPanel.add(matchBtn, rgbc);
        rgbc.gridy = 4;
        rightPanel.add(cancelMatchBtn, rgbc);

        rgbc.gridy = 5;
        rightPanel.add(createRoomBtn, rgbc);
        rgbc.gridy = 6;
        rightPanel.add(joinRoomBtn, rgbc);

        rgbc.gridy = 7;
        rightPanel.add(leaderboardBtn, rgbc);

        gbc.gridx = 1;
        gbc.weightx = 0.6;
        bodyPanel.add(rightPanel, gbc);

        add(bodyPanel, BorderLayout.CENTER);

        // 底部日志窗口
        statusArea = new JTextArea(6, 40);
        statusArea.setEditable(false);
        statusArea.setOpaque(false);
        statusArea.setForeground(new Color(0, 255, 127));
        statusArea.setFont(new Font("Monospaced", Font.PLAIN, 12));
        statusArea.setBorder(BorderFactory.createEmptyBorder(5, 5, 5, 5));

        JScrollPane scrollPane = new JScrollPane(statusArea);
        scrollPane.setOpaque(false);
        scrollPane.getViewport().setOpaque(false);
        scrollPane.setBorder(BorderFactory.createTitledBorder(
                BorderFactory.createLineBorder(new Color(100, 100, 100)),
                "系统日志", 0, 0, new Font("SansSerif", Font.PLAIN, 10), Color.GRAY));
        scrollPane.getViewport().setBackground(new Color(0, 0, 0, 50));

        add(scrollPane, BorderLayout.SOUTH);
    }

    private JPanel createCardPanel(String title) {
        JPanel p = new JPanel(new GridBagLayout()) {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g;
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(PANEL_BG);
                g2.fill(new RoundRectangle2D.Float(0, 0, getWidth(), getHeight(), 15, 15));
                super.paintComponent(g);
            }
        };
        p.setOpaque(false);
        p.setBorder(BorderFactory.createTitledBorder(
                BorderFactory.createEmptyBorder(), title, 2, 0,
                new Font("Impact", Font.PLAIN, 18), new Color(255, 255, 255, 100)));
        return p;
    }

    private JLabel createLabel(String text) {
        JLabel l = new JLabel(text);
        l.setForeground(Color.LIGHT_GRAY);
        l.setFont(new Font("SansSerif", Font.PLAIN, 14));
        return l;
    }

    private JTextField createStyledTextField(String text) {
        JTextField field = new JTextField(text, 15) {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g;
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(FIELD_BG);
                g2.fillRoundRect(0, 0, getWidth(), getHeight(), 10, 10);
                super.paintComponent(g);
            }
        };
        field.setOpaque(false);
        field.setForeground(Color.WHITE);
        field.setCaretColor(Color.WHITE);
        field.setBorder(BorderFactory.createEmptyBorder(5, 10, 5, 10));
        field.setFont(new Font("Monospaced", Font.PLAIN, 14));
        return field;
    }

    private JButton createStyledButton(String text, Color baseColor) {
        JButton btn = new JButton(text) {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g;
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                if (!isEnabled()) {
                    g2.setColor(new Color(60, 60, 60));
                } else if (getModel().isPressed()) {
                    g2.setColor(baseColor.darker());
                } else if (getModel().isRollover()) {
                    g2.setColor(baseColor.brighter());
                } else {
                    g2.setColor(baseColor);
                }
                g2.fillRoundRect(0, 0, getWidth(), getHeight(), 10, 10);
                super.paintComponent(g);
            }
        };
        btn.setForeground(Color.WHITE);
        btn.setFont(new Font("SansSerif", Font.BOLD, 12));
        btn.setFocusPainted(false);
        btn.setBorderPainted(false);
        btn.setContentAreaFilled(false);
        btn.setPreferredSize(new Dimension(150, 35));
        btn.setCursor(new Cursor(Cursor.HAND_CURSOR));
        return btn;
    }

    public void resetState() {
        setupCallbacks();
        SwingUtilities.invokeLater(() -> {
            boolean connected = NetworkManager.getInstance().isConnected();
            System.out.println("LobbyPanel: resetState called. isConnected=" + connected);
            updateButtonStates(connected);

            // Sync user
            User u = WindowManager.getInstance().getCurrentUser();
            if (u != null)
                usernameField.setText(u.getUsername());
        });
    }
}
