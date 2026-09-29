package com.forensics.tool;

import javax.swing.SwingUtilities;

import com.forensics.tool.dao.DatabaseManager;
import com.forensics.tool.ui.MainFrame;

public class App {

    public static void main(String[] args) throws Exception {
        DatabaseManager.initSchema();

        // Swing UI must be built and shown on the Event Dispatch Thread,
        // never on the main thread - this is a hard rule, not a style choice.
        SwingUtilities.invokeLater(() -> {
            MainFrame frame = new MainFrame();
            frame.setVisible(true);
        });
    }
}