package com.forensics.tool.ui;

import com.forensics.tool.dao.CaseDAO;
import com.forensics.tool.model.Case;
import com.forensics.tool.model.User;

import javax.swing.*;
import java.awt.*;
import java.util.List;

public class MainFrame extends JFrame implements CaseSelectedListener {

    private final User currentUser;
    private Case activeCase;
    private final JLabel statusBar = new JLabel("No case selected");
    private final JToggleButton themeToggle = new JToggleButton("Dark Mode");
    private final JButton switchCaseButton = new JButton("Switch / New Case");

    private final JTabbedPane tabs = new JTabbedPane();
    private final ScanResultsPanel scanResultsPanel;
    private final HistoryPanel historyPanel = new HistoryPanel();
    private final CaseDAO caseDAO = new CaseDAO();

    public MainFrame(User currentUser) {
        this.currentUser = currentUser;
        this.scanResultsPanel = new ScanResultsPanel(currentUser);

        setTitle("Forensic Toolkit");
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setSize(1000, 650);
        setLocationRelativeTo(null);

        tabs.addTab("Case Setup", new CaseSetupPanel(this, currentUser));
        tabs.addTab("Scan & Results", scanResultsPanel);
        tabs.addTab("History", historyPanel);
        tabs.addTab("Help", new HelpPanel());

        JLabel appTitle = new JLabel("Forensic Toolkit");
        appTitle.setFont(appTitle.getFont().deriveFont(Font.BOLD, 17f));

        JLabel userLabel = new JLabel("Signed in as: " + currentUser.getUsername());
        userLabel.setBorder(BorderFactory.createEmptyBorder(0, 0, 0, 12));

        themeToggle.addActionListener(e -> {
            ThemeManager.toggle();
            themeToggle.setText(ThemeManager.isDarkMode() ? "Light Mode" : "Dark Mode");
        });

        switchCaseButton.addActionListener(e -> openCaseSwitcher());

        JPanel rightButtons = new JPanel();
        rightButtons.add(userLabel);
        rightButtons.add(switchCaseButton);
        rightButtons.add(themeToggle);

        JPanel topBar = new JPanel(new BorderLayout());
        topBar.setBorder(BorderFactory.createEmptyBorder(4, 4, 12, 4));
        topBar.add(appTitle, BorderLayout.WEST);
        topBar.add(rightButtons, BorderLayout.EAST);

        statusBar.setBorder(BorderFactory.createEmptyBorder(4, 8, 4, 8));

        JPanel content = new JPanel(new BorderLayout());
        content.setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));
        content.add(topBar, BorderLayout.NORTH);
        content.add(tabs, BorderLayout.CENTER);
        content.add(statusBar, BorderLayout.SOUTH);
        setContentPane(content);
    }

    private void openCaseSwitcher() {
        try {
            List<Case> existing = caseDAO.listCasesForUser(currentUser.getUserId());
            int currentId = activeCase != null ? activeCase.getCaseId() : -1;

            CaseSwitcherDialog dialog = new CaseSwitcherDialog(this, existing, currentId, currentUser);
            dialog.setVisible(true);

            if (dialog.isStartNewRequested()) {
                clearActiveCase();
                tabs.setSelectedIndex(0);
            } else if (dialog.getSelectedCase() != null) {
                loadCase(dialog.getSelectedCase());
            } else if (activeCase != null) {
                boolean currentStillExists = caseDAO.listCasesForUser(currentUser.getUserId()).stream()
                        .anyMatch(c -> c.getCaseId() == currentId);
                if (!currentStillExists) {
                    clearActiveCase();
                    tabs.setSelectedIndex(0);
                }
            }
        } catch (Exception ex) {
            JOptionPane.showMessageDialog(this, "Could not load cases: " + ex.getMessage(),
                    "Error", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void clearActiveCase() {
        activeCase = null;
        statusBar.setText("No case selected");
        scanResultsPanel.setActiveCase(null);
        historyPanel.setActiveCase(null);
    }

    public void loadCase(Case existingCase) {
        onCaseSelected(existingCase);
        tabs.setSelectedIndex(1);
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