package com.forensics.tool.ui;

import java.awt.Component;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.io.File;
import java.nio.file.Path;
import java.util.List;

import javax.swing.JButton;
import javax.swing.JFileChooser;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTextField;
import javax.swing.SwingWorker;

import com.forensics.tool.dao.CaseDAO;
import com.forensics.tool.dao.FileRecordDAO;
import com.forensics.tool.engine.ScanEngine;
import com.forensics.tool.model.Case;
import com.forensics.tool.model.ScanResult;

public class CaseSetupPanel extends JPanel {

    private final CaseDAO caseDAO = new CaseDAO();
    private final FileRecordDAO recordDAO = new FileRecordDAO();
    private final CaseSelectedListener listener;
    private final com.forensics.tool.model.User currentUser;
    private final com.forensics.tool.dao.AuditLogDAO auditLogDAO = new com.forensics.tool.dao.AuditLogDAO();


    private final JTextField folderField = new JTextField();
    private final JTextField caseNameField = new JTextField();
    private final JTextField investigatorField = new JTextField();
    private final JLabel statusLabel = new JLabel(" ");

    private File selectedFolder;

    public CaseSetupPanel(CaseSelectedListener listener, com.forensics.tool.model.User currentUser) {
        this.listener = listener;
        this.currentUser = currentUser;
        setLayout(new GridBagLayout());
        buildForm();
    }

    private void buildForm() {
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(8, 8, 8, 8);
        gbc.fill = GridBagConstraints.HORIZONTAL;

        JButton browseButton = new JButton("Browse...");
        browseButton.addActionListener(e -> browseForFolder());

        JButton startButton = new JButton("Create / Load Case");
        startButton.addActionListener(e -> onStartClicked());

        folderField.setEditable(false);

        int row = 0;

        gbc.gridx = 0; gbc.gridy = row; gbc.weightx = 0;
        add(new JLabel("Folder to scan:"), gbc);
        gbc.gridx = 1; gbc.weightx = 1;
        add(folderField, gbc);
        gbc.gridx = 2; gbc.weightx = 0;
        add(browseButton, gbc);
        row++;

        gbc.gridx = 0; gbc.gridy = row; gbc.weightx = 0;
        add(new JLabel("Case name:"), gbc);
        gbc.gridx = 1; gbc.gridwidth = 2; gbc.weightx = 1;
        add(caseNameField, gbc);
        gbc.gridwidth = 1;
        row++;

        gbc.gridx = 0; gbc.gridy = row; gbc.weightx = 0;
        add(new JLabel("Investigator:"), gbc);
        gbc.gridx = 1; gbc.gridwidth = 2; gbc.weightx = 1;
        add(investigatorField, gbc);
        gbc.gridwidth = 1;
        row++;

        gbc.gridx = 1; gbc.gridy = row; gbc.weightx = 0; gbc.fill = GridBagConstraints.NONE;
        add(startButton, gbc);
        row++;

        gbc.gridx = 0; gbc.gridy = row; gbc.gridwidth = 3; gbc.fill = GridBagConstraints.HORIZONTAL;
        add(statusLabel, gbc);
    }

    private void browseForFolder() {
        JFileChooser chooser = new JFileChooser();
        chooser.setFileSelectionMode(JFileChooser.DIRECTORIES_ONLY);
        int result = chooser.showOpenDialog(this);
        if (result == JFileChooser.APPROVE_OPTION) {
            selectedFolder = chooser.getSelectedFile();
            folderField.setText(selectedFolder.getAbsolutePath());
            if (caseNameField.getText().isBlank()) {
                caseNameField.setText("Case for " + selectedFolder.getName());
            }
        }
    }

    private void onStartClicked() {
        if (selectedFolder == null) {
            statusLabel.setText("Please select a folder first.");
            return;
        }
        if (caseNameField.getText().isBlank()) {
            statusLabel.setText("Please enter a case name.");
            return;
        }

        statusLabel.setText("Working...");
        setControlsEnabled(false);

        // Hashing can take time on large folders - never do this on the EDT,
        // or the whole UI freezes. SwingWorker runs it off-thread and safely
        // hands the result back to the EDT in done().
        new SwingWorker<Case, Void>() {
            @Override
                        protected Case doInBackground() throws Exception {
                String folderPath = selectedFolder.getAbsolutePath();
                Case existing = findCaseForFolder(folderPath);
                if (existing != null) {
                    return existing;
                }

                Path root = selectedFolder.toPath();
                ScanResult scan = new ScanEngine().scan(root, null);

                int caseId = caseDAO.createCase(
                        caseNameField.getText(),
                        folderPath,
                        investigatorField.getText(),
                        currentUser.getUserId()
                );
                recordDAO.saveBaseline(caseId, scan.getRecords().values());
                auditLogDAO.log(currentUser.getUserId(), caseId, "CREATE_CASE",
                        "Created case '" + caseNameField.getText() + "' for " + folderPath);
                return caseDAO.getCase(caseId);
            }

            @Override
            protected void done() {
                try {
                    Case result = get();
                    statusLabel.setText("Active case: " + result.getCaseName()
                            + " (ID " + result.getCaseId() + ")");
                    listener.onCaseSelected(result);
                } catch (Exception e) {
                    Throwable cause = e.getCause() != null ? e.getCause() : e;
                    if (cause instanceof com.forensics.tool.exception.InvalidCaseException) {
                        statusLabel.setText("Case error: " + cause.getMessage());
                    } else if (cause instanceof java.io.IOException) {
                        statusLabel.setText("Could not read folder: " + cause.getMessage());
                    } else {
                        statusLabel.setText("Unexpected error: " + cause.getMessage());
                    }
                } finally {
                    setControlsEnabled(true);
                }
            }
        }.execute();
    }

        private Case findCaseForFolder(String folderPath) throws Exception {
        return caseDAO.listCasesForUser(currentUser.getUserId()).stream()
                .filter(c -> c.getFolderPath().equals(folderPath))
                .findFirst()
                .orElse(null);
    }

    private void setControlsEnabled(boolean enabled) {
        for (Component c : getComponents()) {
            c.setEnabled(enabled);
        }
        folderField.setEditable(false); // always stays read-only regardless
    }
}