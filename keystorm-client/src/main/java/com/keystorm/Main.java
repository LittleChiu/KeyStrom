package com.keystorm;

import com.formdev.flatlaf.FlatDarkLaf;
import javax.swing.SwingUtilities;
import javax.swing.UIManager;
import com.keystorm.ui.WindowManager;

public class Main {
    public static void main(String[] args) {
        // Initialize Look and Feel
        try {
            UIManager.setLookAndFeel(new FlatDarkLaf());
            // 设置全局默认字体
            UIManager.put("defaultFont", new java.awt.Font(java.awt.Font.SANS_SERIF, java.awt.Font.PLAIN, 14));
        } catch (Exception ex) {
            System.err.println("Failed to initialize FlatLaf");
        }


        // Start UI on Event Dispatch Thread
        SwingUtilities.invokeLater(() -> {
            WindowManager.getInstance().showLogin();
        });
    }
}
