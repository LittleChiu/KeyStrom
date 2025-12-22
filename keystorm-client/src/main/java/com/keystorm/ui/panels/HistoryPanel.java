package com.keystorm.ui.panels;

import com.keystorm.core.model.User;
import com.keystorm.ui.WindowManager;

import javax.swing.*;
import java.awt.*;

/**
 * 战绩回顾面板
 */
public class HistoryPanel extends JPanel {
    private JTextArea historyArea;
    private User currentUser;

    public HistoryPanel(User user) {
        this.currentUser = user;
        setLayout(new BorderLayout());

        JLabel title = new JLabel("战绩回顾: " + user.getId(), SwingConstants.CENTER);
        title.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 24));
        add(title, BorderLayout.NORTH);

        historyArea = new JTextArea("正在从中心服务器同步战绩...\n");
        historyArea.setEditable(false);
        historyArea.setFont(new Font("Monospaced", Font.PLAIN, 14));
        historyArea.setBackground(new Color(45, 45, 45));
        historyArea.setForeground(Color.WHITE);
        add(new JScrollPane(historyArea), BorderLayout.CENTER);

        JButton backBtn = new JButton("返回大厅");
        backBtn.addActionListener(e -> WindowManager.getInstance().showLobby(currentUser));
        add(backBtn, BorderLayout.SOUTH);

        // 设置网络回调
        setupNetwork();
        // 发送同步请求
        requestHistory();
    }

    private void setupNetwork() {
        com.keystorm.net.NetworkManager.getInstance().setCallbacks(packet -> {
            if (packet.getType() == com.keystorm.net.Packet.Type.HISTORY_RES) {
                // Server reuses userId field for history content
                updateHistoryContent(packet.getUserId());
            }
        }, status -> {
            // Optional: handle connection status
        });
    }

    private void requestHistory() {
        com.keystorm.net.Packet p = new com.keystorm.net.Packet();
        p.setType(com.keystorm.net.Packet.Type.HISTORY_REQ);
        p.setUserId(currentUser.getId());
        com.keystorm.net.NetworkManager.getInstance().sendPacket(p);
    }

    /**
     * 由网络回调调用，更新界面内容
     */
    public void updateHistoryContent(String content) {
        SwingUtilities.invokeLater(() -> {
            if (content == null || content.isEmpty()) {
                historyArea.setText("--- 暂无对战记录 ---");
            } else {
                StringBuilder sb = new StringBuilder();
                sb.append("对战时间             | 得分    | 对手                | 结果\n");
                sb.append("------------------------------------------------------------------\n");
                sb.append(content);
                historyArea.setText(sb.toString());
            }
        });
    }
}
