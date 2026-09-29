package com.forensics.tool.ui;

import java.awt.BorderLayout;

import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.SwingConstants;

public class HistoryPanel extends JPanel {

    public HistoryPanel() {
        setLayout(new BorderLayout());
        add(new JLabel("History - coming next", SwingConstants.CENTER), BorderLayout.CENTER);
    }
}