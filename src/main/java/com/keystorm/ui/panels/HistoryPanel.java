package com.keystorm.ui.panels;

import com.keystorm.core.model.User;
import com.keystorm.db.ScoreDao;
import com.keystorm.ui.WindowManager;

import javax.swing.*;
import java.awt.*;
import java.util.List;

public class HistoryPanel extends JPanel {
    private JTextArea historyArea;
    private User currentUser;

    public HistoryPanel(User user) {
        this.currentUser = user;
        setLayout(new BorderLayout());

        JLabel title = new JLabel("历史战绩: " + user.getId(), SwingConstants.CENTER);
        title.setFont(new Font("Arial", Font.BOLD, 24));
        add(title, BorderLayout.NORTH);

        historyArea = new JTextArea();
        historyArea.setEditable(false);
        historyArea.setFont(new Font("Monospaced", Font.PLAIN, 14));
        add(new JScrollPane(historyArea), BorderLayout.CENTER);

        JButton backBtn = new JButton("返回大厅");
        backBtn.addActionListener(e -> WindowManager.getInstance().showLobby(currentUser));
        add(backBtn, BorderLayout.SOUTH);

        loadHistory();
    }

    private void loadHistory() {
        List<String> history = ScoreDao.getHistory(currentUser.getId());
        StringBuilder sb = new StringBuilder();
        if (history.isEmpty()) {
            sb.append("No matches recorded yet.");
        } else {
            for (String s : history) {
                sb.append(s).append("\n");
            }
        }
        historyArea.setText(sb.toString());
    }
}
