package com.keystorm.ui;

import com.keystorm.ui.panels.GamePanel;
import com.keystorm.ui.panels.LobbyPanel;
import com.keystorm.ui.panels.HistoryPanel;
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

        // 初始化时直接加载大厅
        mainContainer.add(new LobbyPanel(), "LOBBY");
        cardLayout.show(mainContainer, "LOBBY");
        // GamePanel will be added dynamically when starting game to ensure fresh state
    }

    public static WindowManager getInstance() {
        if (instance == null) {
            instance = new WindowManager();
        }
        return instance;
    }

    public void showLogin() {
        // 由于 LoginPanel 已删除，此方法不再有意义，或重定向到大厅
        cardLayout.show(mainContainer, "LOBBY");
        frame.setVisible(true);
    }

    public void showLobby(User user) {
        this.currentUser = user;
        cardLayout.show(mainContainer, "LOBBY");
        // 自动重置大厅状态（按钮可用性等）
        for (java.awt.Component c : mainContainer.getComponents()) {
            if (c instanceof LobbyPanel) {
                ((LobbyPanel) c).resetState();
                break;
            }
        }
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

    // Getter and Setter are provided by Lombok
}
