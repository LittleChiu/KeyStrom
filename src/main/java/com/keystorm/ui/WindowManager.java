package com.keystorm.ui;

import com.keystorm.ui.panels.LoginPanel;
import com.keystorm.ui.panels.GamePanel;
import com.keystorm.ui.panels.LobbyPanel;
import com.keystorm.ui.panels.HistoryPanel;
import com.keystorm.core.model.User;

import javax.swing.*;
import java.awt.CardLayout;

public class WindowManager {
    private static WindowManager instance;
    private JFrame frame;
    private JPanel mainContainer;
    private CardLayout cardLayout;
    private User currentUser;

    private WindowManager() {
        frame = new JFrame("KeyStorm - 键盘风暴");
        frame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        frame.setSize(1024, 768);
        frame.setLocationRelativeTo(null);

        cardLayout = new CardLayout();
        mainContainer = new JPanel(cardLayout);
        frame.add(mainContainer);

        // Add Panels
        mainContainer.add(new LoginPanel(), "LOGIN");
        // GamePanel will be added dynamically when starting game to ensure fresh state
    }

    public static WindowManager getInstance() {
        if (instance == null) {
            instance = new WindowManager();
        }
        return instance;
    }

    public void showLogin() {
        cardLayout.show(mainContainer, "LOGIN");
        frame.setVisible(true);
    }

    public void showLobby(User user) {
        this.currentUser = user;
        // Make sure we only add it once or replace it?
        // CardLayout doesn't easily support "replace", so we can removing old one or
        // check.
        // For simplicity, let's assume one flow.
        mainContainer.add(new LobbyPanel(), "LOBBY");
        cardLayout.show(mainContainer, "LOBBY");
    }

    public void showHistory(User user) {
        this.currentUser = user;
        mainContainer.add(new HistoryPanel(user), "HISTORY");
        cardLayout.show(mainContainer, "HISTORY");
    }

    public void startGame(User user) {
        this.currentUser = user; // Ensure user is set
        GamePanel gamePanel = new GamePanel(currentUser);
        mainContainer.add(gamePanel, "GAME");
        cardLayout.show(mainContainer, "GAME");
        // Don't start immediately if networked?
        // GamePanel should handle "Ready" phase.
        gamePanel.initGame();
        gamePanel.requestFocusInWindow();
    }

    public User getCurrentUser() {
        return currentUser;
    }

    public JFrame getFrame() {
        return frame;
    }
}
