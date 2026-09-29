package com.forensics.tool.ui;

import javax.swing.JFrame;
import javax.swing.JTabbedPane;

public class MainFrame extends JFrame {

    public MainFrame() {
        setTitle("Forensic Toolkit");
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setSize(900, 600);
        setLocationRelativeTo(null); // center on screen

        JTabbedPane tabs = new JTabbedPane();
        tabs.addTab("Case Setup", new CaseSetupPanel());
        tabs.addTab("Scan & Results", new ScanResultsPanel());
        tabs.addTab("History", new HistoryPanel());

        setContentPane(tabs);
    }
}