package com.keystorm.ui.panels;

import com.keystorm.core.GameConfig;
import com.keystorm.net.NetworkManager;
import com.keystorm.ui.WindowManager;
import com.keystorm.util.NetworkUtils;

import javax.swing.*;
import java.awt.*;

public class LobbyPanel extends JPanel {
    private JTextArea statusArea;

    public LobbyPanel() {
        setLayout(new BorderLayout());
        setupUI();

        // Setup Network Callbacks
        NetworkManager.getInstance().setCallbacks(
                packet -> {
                    // Handle packet (e.g. if Status == 1 (Ready) -> Start Game)
                    // For now, if connected, enable "Start Game" or auto-transition?
                    // Requirement 18: "Click Start Game... update status to 1... wait for opponent
                    // 1... then 2 (Playing)"
                    // So this logic belongs in GamePanel or a pre-game stage.
                    // But the transition from Lobby to Game happens when connection is established?
                    // Or we go to GamePanel immediately but in "Waiting" state.

                    // Let's transition to GamePanel when connected, and let GamePanel handle the
                    // "Ready" state handshake.
                },
                status -> SwingUtilities.invokeLater(() -> statusArea.append(status + "\n")));
    }

    private void setupUI() {
        JPanel centerPanel = new JPanel(new GridLayout(1, 2, 20, 0));
        centerPanel.setBorder(BorderFactory.createEmptyBorder(50, 50, 50, 50));

        // --- 难度设置 ---
        JPanel configPanel = new JPanel(new BorderLayout());
        configPanel.setBorder(BorderFactory.createTitledBorder("游戏设置"));

        JSlider speedSlider = new JSlider(5, 30, 10); // 0.5x - 3.0x
        speedSlider.setMajorTickSpacing(5);
        speedSlider.setPaintTicks(true);
        speedSlider.addChangeListener(e -> {
            double val = speedSlider.getValue() / 10.0;
            GameConfig.SPEED_MULTIPLIER = val;
            statusArea.setText("当前速度倍率: " + val + "x");
        });

        configPanel.add(new JLabel("下落速度:"), BorderLayout.NORTH);
        configPanel.add(speedSlider, BorderLayout.CENTER);

        // Host Section
        JPanel hostPanel = new JPanel(new GridBagLayout());
        hostPanel.setBorder(BorderFactory.createTitledBorder("建立主机 (服务端)"));

        GridBagConstraints gbcHost = new GridBagConstraints();
        gbcHost.gridx = 0;
        gbcHost.gridy = 0;
        gbcHost.insets = new Insets(5, 5, 5, 5);

        // Show Local IP
        hostPanel.add(new JLabel("本机 IP: " + NetworkUtils.getLocalIPAddress()), gbcHost);

        JButton hostBtn = new JButton("启动服务器");
        hostBtn.addActionListener(e -> {
            if (NetworkManager.getInstance().isServerRunning() || NetworkManager.getInstance().isConnected()) {
                NetworkManager.getInstance().stopServer();
                hostBtn.setText("启动服务器");
                statusArea.append("服务器已手动停止。\n");
            } else {
                NetworkManager.getInstance().startServer();
                hostBtn.setText("停止服务器");
                waitForConnection();
            }
        });

        gbcHost.gridy = 1;
        hostPanel.add(hostBtn, gbcHost);

        // Join Section
        JPanel joinPanel = new JPanel(new GridBagLayout());
        joinPanel.setBorder(BorderFactory.createTitledBorder("加入游戏 (客户端)"));
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.gridx = 0;
        gbc.gridy = 0;
        joinPanel.add(new JLabel("目标 IP:"), gbc);

        JTextField ipField = new JTextField("127.0.0.1", 15);
        gbc.gridy = 1;
        joinPanel.add(ipField, gbc);

        JButton joinBtn = new JButton("连接");
        joinBtn.addActionListener(e -> {
            // Stop server if running
            if (NetworkManager.getInstance().isServerRunning()) {
                NetworkManager.getInstance().stopServer();
                hostBtn.setText("启动服务器"); // Update host button text
                statusArea.append("停止本地服务器以进行连接...\n");
            }
            NetworkManager.getInstance().connectToServer(ipField.getText());
            waitForConnection();
        });
        gbc.gridy = 2;
        joinPanel.add(joinBtn, gbc);

        centerPanel.add(hostPanel);
        centerPanel.add(joinPanel);

        // Use a container for config + buttons?
        // Or put config in NORTH instead of SOUTH of center? Only changing layout
        // slightly.
        JPanel mainCenter = new JPanel(new BorderLayout());
        mainCenter.add(centerPanel, BorderLayout.CENTER);
        mainCenter.add(configPanel, BorderLayout.NORTH);

        add(mainCenter, BorderLayout.CENTER);

        // Status
        statusArea = new JTextArea(5, 40);
        statusArea.setEditable(false);
        add(new JScrollPane(statusArea), BorderLayout.SOUTH);

        // Soloplay
        JPanel bottomPanel = new JPanel(new GridLayout(2, 1));
        JButton soloBtn = new JButton("单人练习模式");
        soloBtn.addActionListener(e -> {
            // Stop networking
            NetworkManager.getInstance().close();
            hostBtn.setText("启动服务器");

            WindowManager.getInstance().startGame(WindowManager.getInstance().getCurrentUser());
        });

        JButton historyBtn = new JButton("查看历史战绩");
        historyBtn.addActionListener(e -> {
            NetworkManager.getInstance().close();
            hostBtn.setText("启动服务器");
            WindowManager.getInstance().showHistory(WindowManager.getInstance().getCurrentUser());
        });

        bottomPanel.add(soloBtn);
        bottomPanel.add(historyBtn);
        add(bottomPanel, BorderLayout.NORTH);
    }

    private void waitForConnection() {
        // Wait for NetworkManager to report "Connected"
        // This is a simplified "polling" or we rely on the callback.
        // I'll update the callback in the constructor to switch view.
        NetworkManager.getInstance().setCallbacks(
                packet -> {
                }, // Will handle in GamePanel
                status -> {
                    SwingUtilities.invokeLater(() -> {
                        statusArea.append(status + "\n");
                        if (status.startsWith("Connected") || status.startsWith("Opponent connected")) {
                            // Delay slightly then switch
                            Timer t = new Timer(1000, e -> WindowManager.getInstance()
                                    .startGame(WindowManager.getInstance().getCurrentUser()));
                            t.setRepeats(false);
                            t.start();
                        }
                    });
                });
    }
}
