package com.forensics.tool.ui;

import javax.swing.BorderFactory;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTabbedPane;

import com.forensics.tool.model.Case;

public class MainFrame extends JFrame implements CaseSelectedListener {

    private Case activeCase;
    private final JLabel statusBar = new JLabel("No case selected");

    private final ScanResultsPanel scanResultsPanel = new ScanResultsPanel();
    private final HistoryPanel historyPanel = new HistoryPanel();

    public MainFrame() {
        setTitle("Forensic Toolkit");
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setSize(900, 600);
        setLocationRelativeTo(null);

        JTabbedPane tabs = new JTabbedPane();
        tabs.addTab("Case Setup", new CaseSetupPanel(this));
        tabs.addTab("Scan & Results", scanResultsPanel);
        tabs.addTab("History", historyPanel);

        statusBar.setBorder(BorderFactory.createEmptyBorder(4, 8, 4, 8));

        JPanel content = new JPanel(new java.awt.BorderLayout());
        content.add(tabs, java.awt.BorderLayout.CENTER);
        content.add(statusBar, java.awt.BorderLayout.SOUTH);
        setContentPane(content);
    }

    @Override
    public void onCaseSelected(Case activeCase) {
        this.activeCase = activeCase;
        statusBar.setText("Active case: " + activeCase.getCaseName()
                + " (ID " + activeCase.getCaseId() + ") - " + activeCase.getFolderPath());
        scanResultsPanel.setActiveCase(activeCase);
        historyPanel.setActiveCase(activeCase);
    }
}