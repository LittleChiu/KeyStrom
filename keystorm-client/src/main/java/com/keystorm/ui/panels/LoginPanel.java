package com.keystorm.ui.panels;

import com.keystorm.core.model.User;
import com.keystorm.net.NetworkManager;
import com.keystorm.net.Packet;
import com.keystorm.ui.WindowManager;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.geom.RoundRectangle2D;

public class LoginPanel extends JPanel {
    private JTextField usernameField;
    private JPasswordField passwordField;
    private JTextField hostField;
    private JButton loginButton;
    private JButton registerButton;
    private JLabel statusLabel;

    // 颜色主题
    private static final Color BG_COLOR_1 = new Color(20, 20, 30);
    private static final Color BG_COLOR_2 = new Color(40, 40, 60);
    private static final Color ACCENT_COLOR = new Color(0, 255, 200);
    private static final Color TEXT_COLOR = Color.WHITE;
    private static final Color FIELD_BG = new Color(255, 255, 255, 20);

    public LoginPanel() {
        setLayout(new GridBagLayout());
        setBackground(BG_COLOR_1);
        initUI();
    }

    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g);
        Graphics2D g2 = (Graphics2D) g;
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

        // 绘制渐变背景
        GradientPaint gp = new GradientPaint(0, 0, BG_COLOR_1, 0, getHeight(), BG_COLOR_2);
        g2.setPaint(gp);
        g2.fillRect(0, 0, getWidth(), getHeight());

        // 绘制一些装饰性的几何图形
        g2.setColor(new Color(255, 255, 255, 10));
        g2.fillOval(-100, -100, 400, 400);
        g2.fillOval(getWidth() - 200, getHeight() - 200, 300, 300);
    }

    private void initUI() {
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(15, 15, 15, 15);
        gbc.fill = GridBagConstraints.HORIZONTAL;

        // Container panel for center content
        JPanel contentPanel = new JPanel(new GridBagLayout());
        contentPanel.setOpaque(false);
        contentPanel.setBorder(new EmptyBorder(40, 60, 40, 60));

        // Background for content panel (semi-transparent card)
        JPanel cardPanel = new JPanel(new GridBagLayout()) {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g;
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(new Color(0, 0, 0, 100));
                g2.fill(new RoundRectangle2D.Float(0, 0, getWidth(), getHeight(), 20, 20));
                super.paintComponent(g);
            }
        };
        cardPanel.setOpaque(false);

        // Title
        JLabel titleLabel = new JLabel("KEYSTORM", SwingConstants.CENTER); // Brand name stays
        titleLabel.setForeground(ACCENT_COLOR);
        titleLabel.setFont(new Font("Impact", Font.PLAIN, 48));
        GridBagConstraints titleGbc = new GridBagConstraints();
        titleGbc.gridx = 0;
        titleGbc.gridy = 0;
        titleGbc.gridwidth = 2;
        titleGbc.insets = new Insets(0, 0, 30, 0);
        cardPanel.add(titleLabel, titleGbc);

        // Host Input
        addStyledField(cardPanel, "服务器:", hostField = createStyledTextField("localhost:8888"), 1);

        // Username Input
        addStyledField(cardPanel, "用户名:", usernameField = createStyledTextField(""), 2);

        // Password Input
        addStyledField(cardPanel, "密码:", passwordField = createStyledPasswordField(), 3);

        // Buttons
        JPanel buttonPanel = new JPanel(new FlowLayout(FlowLayout.CENTER, 20, 0));
        buttonPanel.setOpaque(false);

        loginButton = createStyledButton("登录", new Color(0, 180, 100));
        loginButton.addActionListener(e -> attemptAuth(Packet.Type.LOGIN));
        buttonPanel.add(loginButton);

        registerButton = createStyledButton("注册", new Color(200, 100, 50));
        registerButton.addActionListener(e -> attemptAuth(Packet.Type.REGISTER));
        buttonPanel.add(registerButton);

        GridBagConstraints btnGbc = new GridBagConstraints();
        btnGbc.gridx = 0;
        btnGbc.gridy = 4;
        btnGbc.gridwidth = 2;
        btnGbc.insets = new Insets(20, 0, 10, 0);
        cardPanel.add(buttonPanel, btnGbc);

        // Status Label
        statusLabel = new JLabel("准备连接", SwingConstants.CENTER);
        statusLabel.setForeground(new Color(150, 150, 150));
        statusLabel.setFont(new Font("SansSerif", Font.PLAIN, 12));
        GridBagConstraints statusGbc = new GridBagConstraints();
        statusGbc.gridx = 0;
        statusGbc.gridy = 5;
        statusGbc.gridwidth = 2;
        cardPanel.add(statusLabel, statusGbc);

        // Add card to main panel
        add(cardPanel);

        // Setup initial network callback for login response
        System.out.println("LoginPanel: Setting up network callbacks...");
        NetworkManager.getInstance().setCallbacks(this::handlePacket, msg -> {
            SwingUtilities.invokeLater(() -> statusLabel.setText(msg));
        });
    }

    private void addStyledField(JPanel panel, String labelText, JComponent field, int y) {
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.fill = GridBagConstraints.HORIZONTAL;
        gbc.insets = new Insets(5, 5, 5, 5);

        JLabel label = new JLabel(labelText);
        label.setForeground(TEXT_COLOR);
        label.setFont(new Font("SansSerif", Font.BOLD, 14));
        gbc.gridx = 0;
        gbc.gridy = y;
        gbc.weightx = 0.3;
        panel.add(label, gbc);

        gbc.gridx = 1;
        gbc.weightx = 0.7;
        panel.add(field, gbc);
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
        styleField(field);
        return field;
    }

    private JPasswordField createStyledPasswordField() {
        JPasswordField field = new JPasswordField(15) {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g;
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(FIELD_BG);
                g2.fillRoundRect(0, 0, getWidth(), getHeight(), 10, 10);
                super.paintComponent(g);
            }
        };
        styleField(field);
        return field;
    }

    private void styleField(JTextField field) {
        field.setOpaque(false);
        field.setForeground(Color.WHITE);
        field.setCaretColor(Color.WHITE);
        field.setBorder(BorderFactory.createEmptyBorder(5, 10, 5, 10));
        field.setFont(new Font("Monospaced", Font.PLAIN, 14));
    }

    private JButton createStyledButton(String text, Color baseColor) {
        JButton btn = new JButton(text) {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g;
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                if (getModel().isPressed()) {
                    g2.setColor(baseColor.darker());
                } else if (getModel().isRollover()) {
                    g2.setColor(baseColor.brighter());
                } else {
                    g2.setColor(baseColor);
                }
                g2.fillRoundRect(0, 0, getWidth(), getHeight(), 15, 15);
                super.paintComponent(g);
            }
        };
        btn.setForeground(Color.WHITE);
        btn.setFont(new Font("SansSerif", Font.BOLD, 14));
        btn.setFocusPainted(false);
        btn.setBorderPainted(false);
        btn.setContentAreaFilled(false);
        btn.setPreferredSize(new Dimension(100, 35));
        btn.setCursor(new Cursor(Cursor.HAND_CURSOR));
        return btn;
    }

    private void attemptAuth(Packet.Type type) {
        String host = hostField.getText().trim();
        String user = usernameField.getText().trim();
        String pass = new String(passwordField.getPassword()).trim();

        if (user.isEmpty() || pass.isEmpty()) {
            statusLabel.setText("用户名和密码不能为空");
            return;
        }

        try {
            String[] parts = host.split(":");
            String ip = parts[0];
            int port = Integer.parseInt(parts[1]);

            statusLabel.setText("正在连接 " + host + "...");
            loginButton.setEnabled(false);
            registerButton.setEnabled(false);

            Runnable sendPacketLogic = () -> {
                Packet p = new Packet();
                p.setType(type);
                p.setUserId(user);
                p.setPassword(pass);
                System.out.println("LoginPanel: Sending " + type + " packet for " + user);
                NetworkManager.getInstance().sendPacket(p);
                SwingUtilities.invokeLater(() -> statusLabel.setText("请求已发送，等待响应..."));
            };

            if (!NetworkManager.getInstance().isConnected()) {
                NetworkManager.getInstance().connect(ip, port, sendPacketLogic, errMsg -> {
                    SwingUtilities.invokeLater(() -> {
                        statusLabel.setText("连接错误: " + errMsg);
                        loginButton.setEnabled(true);
                        registerButton.setEnabled(true);
                    });
                });
            } else {
                sendPacketLogic.run();
            }

        } catch (Exception ex) {
            statusLabel.setText("错误: " + ex.getMessage());
            ex.printStackTrace();
            loginButton.setEnabled(true);
            registerButton.setEnabled(true);
        }
    }

    private void handlePacket(Packet p) {
        System.out.println("LoginPanel: Received packet " + p.getType() + " status=" + p.getStatus());
        SwingUtilities.invokeLater(() -> {
            loginButton.setEnabled(true);
            registerButton.setEnabled(true);

            if (p.getType() == Packet.Type.LOGIN) {
                if (p.getStatus() == 0) {
                    statusLabel.setText("登录成功！正在进入大厅...");
                    User u = new User();
                    u.setId(p.getUserId());
                    u.setUsername(p.getUserId());
                    // TODO: parse stats
                    WindowManager.getInstance().showLobby(u);
                } else {
                    statusLabel.setText("登录失败。请检查用户名或密码。");
                }
            } else if (p.getType() == Packet.Type.REGISTER) {
                if (p.getStatus() == 0) {
                    statusLabel.setText("注册成功！请登录。");
                    statusLabel.setForeground(ACCENT_COLOR);
                } else {
                    statusLabel.setText("注册失败 (用户已存在?)");
                    statusLabel.setForeground(Color.RED);
                }
            }
        });
    }
}
