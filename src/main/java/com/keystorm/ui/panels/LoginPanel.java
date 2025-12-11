package com.keystorm.ui.panels;

import com.keystorm.core.model.User;
import com.keystorm.db.DatabaseManager;
import com.keystorm.db.UserDao;
import com.keystorm.ui.WindowManager;
import com.keystorm.util.NetworkUtils;

import javax.swing.*;
import java.awt.*;

public class LoginPanel extends JPanel {
    private JTextField nameField;
    private JLabel idLabel;

    public LoginPanel() {
        DatabaseManager.initDatabase(); // Ensure DB is ready
        setLayout(new GridBagLayout());
        setupUI();
    }

    private void setupUI() {
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(10, 10, 10, 10);
        gbc.fill = GridBagConstraints.HORIZONTAL;

        // Title
        JLabel titleLabel = new JLabel("键盘风暴", SwingConstants.CENTER);
        titleLabel.setFont(new Font("Arial", Font.BOLD, 36));
        gbc.gridx = 0;
        gbc.gridy = 0;
        gbc.gridwidth = 2;
        add(titleLabel, gbc);

        // ID
        String ip = NetworkUtils.getLocalIPAddress();
        String userId = NetworkUtils.generateUserIdFromIP(ip);

        gbc.gridy = 1;
        gbc.gridwidth = 1;
        add(new JLabel("您的 ID (自动生成):"), gbc);

        idLabel = new JLabel(userId);
        idLabel.setFont(new Font("Monospaced", Font.BOLD, 14));
        gbc.gridx = 1;
        add(idLabel, gbc);

        // Name
        gbc.gridx = 0;
        gbc.gridy = 2;
        add(new JLabel("请输入昵称:"), gbc);

        nameField = new JTextField(15);
        gbc.gridx = 1;
        add(nameField, gbc);

        // Button
        JButton loginBtn = new JButton("进入战场");
        loginBtn.setFont(new Font("Arial", Font.BOLD, 14));
        loginBtn.addActionListener(e -> login(userId, ip));

        gbc.gridx = 0;
        gbc.gridy = 3;
        gbc.gridwidth = 2;
        gbc.fill = GridBagConstraints.NONE;
        add(loginBtn, gbc);
    }

    private void login(String id, String ip) {
        String name = nameField.getText().trim();
        // Allow empty check logic (removed mandatory check for simplicity or re-add)
        if (name.isEmpty())
            name = "Player";

        User user = new User(id, ip);
        // Persist
        UserDao.saveOrUpdateUser(user);

        WindowManager.getInstance().showLobby(user);
    }
}
