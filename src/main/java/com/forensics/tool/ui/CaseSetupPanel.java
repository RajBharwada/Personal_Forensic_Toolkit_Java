package com.forensics.tool.ui;

import java.awt.BorderLayout;

import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.SwingConstants;

public class CaseSetupPanel extends JPanel {

    public CaseSetupPanel() {
        setLayout(new BorderLayout());
        add(new JLabel("Case Setup - coming next", SwingConstants.CENTER), BorderLayout.CENTER);
    }
}