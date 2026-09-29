package com.forensics.tool.ui;

import java.awt.BorderLayout;

import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.SwingConstants;

public class ScanResultsPanel extends JPanel {

    public ScanResultsPanel() {
        setLayout(new BorderLayout());
        add(new JLabel("Scan Results - coming next", SwingConstants.CENTER), BorderLayout.CENTER);
    }
}