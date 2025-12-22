package com.keystorm.ui;

import com.keystorm.ui.panels.GamePanel;
import com.keystorm.ui.panels.LobbyPanel;
import com.keystorm.ui.panels.HistoryPanel;
import com.keystorm.ui.panels.LoginPanel;
import com.keystorm.core.model.User;

import lombok.Getter;
import lombok.Setter;

import javax.swing.*;
import java.awt.CardLayout;

@Getter
public class WindowManager {
    private static WindowManager instance;
    private JFrame frame;
    private JPanel mainContainer;
    private CardLayout cardLayout;
    @Setter
    private User currentUser;

    private WindowManager() {
        frame = new JFrame("KeyStorm - 键盘风暴");
        frame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        frame.setSize(1024, 768);
        frame.setLocationRelativeTo(null);

        cardLayout = new CardLayout();
        mainContainer = new JPanel(cardLayout);
        frame.add(mainContainer);

        // 初始化时加载各个面板
        // 初始化时加载各个面板
        mainContainer.add(new LoginPanel(), "LOGIN");
        // mainContainer.add(new LobbyPanel(), "LOBBY"); // Lazy load in showLobby

        // 默认显示登录界面
        cardLayout.show(mainContainer, "LOGIN");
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

        LobbyPanel lobby = null;
        for (java.awt.Component c : mainContainer.getComponents()) {
            if (c instanceof LobbyPanel) {
                lobby = (LobbyPanel) c;
                break;
            }
        }

        if (lobby == null) {
            lobby = new LobbyPanel();
            mainContainer.add(lobby, "LOBBY");
        }

        lobby.resetState();
        cardLayout.show(mainContainer, "LOBBY");
    }

    public void showHistory(User user) {
        this.currentUser = user;
        mainContainer.add(new HistoryPanel(user), "HISTORY");
        cardLayout.show(mainContainer, "HISTORY");
    }

    public void startGame(User user, boolean isSolo) {
        this.currentUser = user; // Ensure user is set
        GamePanel gamePanel = new GamePanel(currentUser, isSolo);
        mainContainer.add(gamePanel, "GAME");
        cardLayout.show(mainContainer, "GAME");
        // Don't start immediately if networked?
        // GamePanel should handle "Ready" phase.
        gamePanel.initGame();
        gamePanel.requestFocusInWindow();
    }

    // Overload for backward compatibility (defaults to network check logic, but we
    // prefer explicit)
    public void startGame(User user) {
        startGame(user, false);
    }

    // Getter and Setter are provided by Lombok
}
