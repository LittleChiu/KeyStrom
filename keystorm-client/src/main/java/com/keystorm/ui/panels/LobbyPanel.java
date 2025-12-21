package com.keystorm.ui.panels;

import com.keystorm.net.NetworkManager;
import com.keystorm.net.Packet;
import com.keystorm.ui.WindowManager;
import com.keystorm.core.model.User;
import com.keystorm.util.NetworkUtils;

import javax.swing.*;
import java.awt.*;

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

    public LobbyPanel() {
        setLayout(new BorderLayout());
        setupUI();
        setupCallbacks();
    }

    private void setupCallbacks() {
        // 设置网络回调
        NetworkManager.getInstance().setCallbacks(
                packet -> {
                    if (packet.getType() == com.keystorm.net.Packet.Type.MATCH_FOUND) {
                        SwingUtilities.invokeLater(() -> {
                            statusArea.append("匹配成功！对手 ID: " + packet.getUserId() + "\n");
                            statusArea.append("准备进入游戏...\n");
                            Timer t = new Timer(1500, e -> WindowManager.getInstance()
                                    .startGame(WindowManager.getInstance().getCurrentUser()));
                            t.setRepeats(false);
                            t.start();
                        });
                    } else if (packet.getType() == com.keystorm.net.Packet.Type.LEADERBOARD_RES) {
                        SwingUtilities.invokeLater(() -> {
                            JOptionPane.showMessageDialog(this,
                                    "--- 全球排行榜 ---\n" + packet.getUserId(),
                                    "排行榜", JOptionPane.INFORMATION_MESSAGE);
                        });
                    } else if (packet.getType() == com.keystorm.net.Packet.Type.HISTORY_RES) {
                        // 如果当前显示的是历史面板，则更新它
                        Component currentComp = WindowManager.getInstance().getMainContainer().getComponent(0);
                        // 注意：这里由于 CardLayout 的特性，可能需要更精确的查找方式
                        // 但作为演示，我们可以直接尝试通知当前的面板（如果它是 HistoryPanel）
                        for (Component c : WindowManager.getInstance().getMainContainer().getComponents()) {
                            if (c.isVisible() && c instanceof HistoryPanel) {
                                ((HistoryPanel) c).updateHistoryContent(packet.getUserId());
                            }
                        }
                    }
                },
                status -> SwingUtilities.invokeLater(() -> {
                    if (statusArea != null)
                        statusArea.append(status + "\n");
                    // 核心修复：如果连接断开或失败，恢复“连接”按钮为可用状态
                    if (status.contains("失败") || status.contains("断开")) {
                        if (connectBtn != null)
                            connectBtn.setEnabled(true);
                        if (matchBtn != null) {
                            matchBtn.setEnabled(false);
                            matchBtn.setText("开始匹配");
                        }
                        if (cancelMatchBtn != null)
                            cancelMatchBtn.setVisible(false);
                    }
                }));
    }

    private void setupUI() {
        // 顶部页眉
        JPanel headerPanel = new JPanel(new GridLayout(2, 1));
        headerPanel.setBackground(new Color(45, 45, 45));
        headerPanel.setBorder(BorderFactory.createEmptyBorder(20, 0, 20, 0));

        JLabel titleLabel = new JLabel("KeyStorm", SwingConstants.CENTER);
        titleLabel.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 48));
        titleLabel.setForeground(new Color(0, 191, 255));

        JLabel subtitleLabel = new JLabel("跨时空录入对决 · 全球数据实时同步", SwingConstants.CENTER);
        subtitleLabel.setFont(new Font(Font.SANS_SERIF, Font.ITALIC, 16));
        subtitleLabel.setForeground(Color.LIGHT_GRAY);

        headerPanel.add(titleLabel);
        headerPanel.add(subtitleLabel);
        add(headerPanel, BorderLayout.NORTH);

        // 中部核心逻辑区
        JPanel bodyPanel = new JPanel(new GridBagLayout());
        bodyPanel.setBorder(BorderFactory.createEmptyBorder(20, 40, 20, 40));
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.fill = GridBagConstraints.BOTH;
        gbc.weighty = 1.0;

        // 左侧：档案管理 (纯内存操作，不再持久化到本地)
        JPanel leftPanel = new JPanel(new GridBagLayout());
        leftPanel.setBorder(BorderFactory.createTitledBorder(BorderFactory.createLineBorder(Color.GRAY), "临时档案"));
        GridBagConstraints lgbc = new GridBagConstraints();
        lgbc.insets = new Insets(15, 15, 15, 15);
        lgbc.fill = GridBagConstraints.HORIZONTAL;
        lgbc.gridx = 0;

        lgbc.gridy = 0;
        leftPanel.add(new JLabel("输入用户名进入系统:"), lgbc);

        // 默认生成随机名，不从本地数据库读取
        String defaultName = NetworkUtils.generateRandomUserId();
        usernameField = new JTextField(defaultName, 12);
        usernameField.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 18));
        usernameField.setHorizontalAlignment(JTextField.CENTER);
        lgbc.gridy = 1;
        leftPanel.add(usernameField, lgbc);

        JButton historyBtn = new JButton("同步云端战绩");
        historyBtn.addActionListener(e -> {
            String name = usernameField.getText().trim();
            if (!name.isEmpty()) {
                User user = new User(name, "127.0.0.1");
                WindowManager.getInstance().showHistory(user);
            }
        });
        lgbc.gridy = 2;
        lgbc.insets = new Insets(30, 15, 15, 15);
        leftPanel.add(historyBtn, lgbc);

        gbc.gridx = 0;
        gbc.weightx = 0.4;
        bodyPanel.add(leftPanel, gbc);

        // 右侧：游戏控制
        JPanel rightPanel = new JPanel(new GridBagLayout());
        rightPanel.setBorder(
                BorderFactory.createTitledBorder(BorderFactory.createLineBorder(new Color(0, 191, 255)), "控制中心"));
        GridBagConstraints rgbc = new GridBagConstraints();
        rgbc.insets = new Insets(10, 20, 10, 20);
        rgbc.fill = GridBagConstraints.HORIZONTAL;
        rgbc.gridx = 0;

        JButton soloBtn = new JButton("本地对战练习 (无存档)");
        soloBtn.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 16));
        soloBtn.addActionListener(e -> {
            String name = usernameField.getText().trim();
            if (name.isEmpty())
                return;
            User user = new User(name, "127.0.0.1");
            WindowManager.getInstance().setCurrentUser(user);
            NetworkManager.getInstance().close();
            WindowManager.getInstance().startGame(user);
        });
        rgbc.gridy = 0;
        rightPanel.add(soloBtn, rgbc);

        JSeparator sep = new JSeparator();
        rgbc.gridy = 1;
        rgbc.insets = new Insets(20, 20, 20, 20);
        rightPanel.add(sep, rgbc);

        // 服务器连接区
        JPanel serverCtrl = new JPanel(new GridBagLayout());
        GridBagConstraints scgbc = new GridBagConstraints();
        scgbc.fill = GridBagConstraints.HORIZONTAL;
        scgbc.insets = new Insets(5, 5, 5, 5);

        JTextField ipField = new JTextField("127.0.0.1", 10);
        scgbc.gridx = 0;
        scgbc.gridy = 0;
        serverCtrl.add(new JLabel("服务器IP:"), scgbc);
        scgbc.gridx = 1;
        serverCtrl.add(ipField, scgbc);

        connectBtn = new JButton("连接");
        matchBtn = new JButton("开始匹配");
        cancelMatchBtn = new JButton("取消匹配");
        cancelMatchBtn.setVisible(false);
        JButton leaderboardBtn = new JButton("全球排行榜");
        matchBtn.setEnabled(false);

        connectBtn.addActionListener(e -> {
            String ip = ipField.getText().trim();
            String name = usernameField.getText().trim();
            if (name.isEmpty())
                return;
            WindowManager.getInstance().setCurrentUser(new User(name, "127.0.0.1"));
            NetworkManager.getInstance().connectToServer(ip, name);
            connectBtn.setEnabled(false);
            matchBtn.setEnabled(true);
        });

        matchBtn.addActionListener(e -> {
            String name = usernameField.getText().trim();
            Packet p = new Packet();
            p.setType(Packet.Type.MATCH_REQUEST);
            p.setUserId(name);
            NetworkManager.getInstance().sendPacket(p);
            statusArea.append("[系统] 正在寻找全球对手...\n");
            matchBtn.setEnabled(false);
            matchBtn.setText("匹配中...");
            cancelMatchBtn.setVisible(true);
        });

        cancelMatchBtn.addActionListener(e -> {
            Packet p = new Packet();
            p.setType(Packet.Type.MATCH_CANCEL);
            NetworkManager.getInstance().sendPacket(p);
            statusArea.append("[系统] 已取消匹配\n");
            matchBtn.setEnabled(true);
            matchBtn.setText("开始匹配");
            cancelMatchBtn.setVisible(false);
        });

        leaderboardBtn.addActionListener(e -> {
            Packet p = new Packet();
            p.setType(Packet.Type.LEADERBOARD_REQ);
            NetworkManager.getInstance().sendPacket(p);
            statusArea.append("[系统] 正在请求排行数据...\n");
        });

        scgbc.gridx = 0;
        scgbc.gridy = 1;
        serverCtrl.add(connectBtn, scgbc);
        scgbc.gridx = 1;
        serverCtrl.add(matchBtn, scgbc);
        scgbc.gridx = 0;
        scgbc.gridy = 2;
        scgbc.gridwidth = 2;
        serverCtrl.add(leaderboardBtn, scgbc);

        scgbc.gridx = 1;
        scgbc.gridy = 2;
        serverCtrl.add(cancelMatchBtn, scgbc);

        rgbc.gridy = 2;
        rgbc.insets = new Insets(5, 20, 10, 20);
        rightPanel.add(serverCtrl, rgbc);

        gbc.gridx = 1;
        gbc.weightx = 0.6;
        bodyPanel.add(rightPanel, gbc);

        add(bodyPanel, BorderLayout.CENTER);

        // 底部日志窗口
        statusArea = new JTextArea(6, 40);
        statusArea.setEditable(false);
        statusArea.setBackground(new Color(30, 30, 30));
        statusArea.setForeground(new Color(0, 255, 127));
        statusArea.setFont(new Font("Monospaced", Font.PLAIN, 13));
        statusArea.setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));

        JScrollPane scrollPane = new JScrollPane(statusArea);
        scrollPane.setBorder(BorderFactory.createTitledBorder(null, "系统日志", 0, 0, null, Color.GRAY));
        add(scrollPane, BorderLayout.SOUTH);
    }

    public void resetState() {
        // [核心修复] 重新注册网络回调，防止 GamePanel 覆盖后失效
        setupCallbacks();

        SwingUtilities.invokeLater(() -> {
            if (NetworkManager.getInstance().isConnected()) {
                if (connectBtn != null)
                    connectBtn.setEnabled(false);
                if (matchBtn != null) {
                    matchBtn.setEnabled(true);
                    matchBtn.setEnabled(true);
                    matchBtn.setText("开始匹配");
                }
                if (cancelMatchBtn != null)
                    cancelMatchBtn.setVisible(false);
            } else {
                if (connectBtn != null)
                    connectBtn.setEnabled(true);
                if (matchBtn != null) {
                    matchBtn.setEnabled(false);
                    matchBtn.setText("开始匹配");
                }
                if (cancelMatchBtn != null)
                    cancelMatchBtn.setVisible(false);
            }
        });
    }
}
