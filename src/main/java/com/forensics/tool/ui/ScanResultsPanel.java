package com.forensics.tool.ui;

import java.awt.BorderLayout;
import java.io.File;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import javax.swing.JButton;
import javax.swing.JFileChooser;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JProgressBar;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.SwingWorker;

import com.forensics.tool.dao.FileRecordDAO;
import com.forensics.tool.dao.ScanHistoryDAO;
import com.forensics.tool.engine.AnomalyDetector;
import com.forensics.tool.engine.BaselineComparator;
import com.forensics.tool.engine.ScanEngine;
import com.forensics.tool.model.Anomaly;
import com.forensics.tool.model.Case;
import com.forensics.tool.model.ChangeType;
import com.forensics.tool.model.DiffEntry;
import com.forensics.tool.model.FileRecord;
import com.forensics.tool.model.ScanResult;
import com.forensics.tool.report.ReportExporter;

public class ScanResultsPanel extends JPanel {

    private final FileRecordDAO recordDAO = new FileRecordDAO();
    private final ScanHistoryDAO historyDAO = new ScanHistoryDAO();

    private final ResultsTableModel tableModel = new ResultsTableModel();
    private final JTable table = new JTable(tableModel);
    private final JProgressBar progressBar = new JProgressBar();
    private final JButton runScanButton = new JButton("Run Scan");
    private final JLabel summaryLabel = new JLabel(" ");

    private Case activeCase;

    private final JButton exportButton = new JButton("Export Report");
    private List<DiffEntry> lastDiff;
    private List<Anomaly> lastAnomalies;
    private final JButton acceptBaselineButton = new JButton("Accept as New Baseline");
    private Map<String, FileRecord> lastScanRecords;

    private final com.forensics.tool.dao.UserDAO userDAO = new com.forensics.tool.dao.UserDAO();
    private final com.forensics.tool.dao.AuditLogDAO auditLogDAO = new com.forensics.tool.dao.AuditLogDAO();
    private final com.forensics.tool.model.User currentUser;

    public ScanResultsPanel(com.forensics.tool.model.User currentUser) {
        this.currentUser = currentUser;
        setLayout(new BorderLayout());

        table.setDefaultRenderer(Object.class, new StatusRowRenderer(tableModel));
        table.getColumnModel().getColumn(0).setPreferredWidth(400);
        table.setRowHeight(28);

        JPanel topPanel = new JPanel(new BorderLayout());
        runScanButton.setEnabled(false);
        runScanButton.addActionListener(e -> runScan());
        exportButton.setEnabled(false);
        exportButton.addActionListener(e -> exportReport());
        acceptBaselineButton.setEnabled(false);
        acceptBaselineButton.addActionListener(e -> acceptAsBaseline());

        JPanel buttonRow = new JPanel();
        buttonRow.add(runScanButton);
        buttonRow.add(exportButton);
        buttonRow.add(acceptBaselineButton);

        topPanel.add(buttonRow, BorderLayout.WEST);
        topPanel.add(progressBar, BorderLayout.CENTER);

        add(topPanel, BorderLayout.NORTH);
        add(new JScrollPane(table), BorderLayout.CENTER);
        add(summaryLabel, BorderLayout.SOUTH);
    }

    public void setActiveCase(Case activeCase) {
        this.activeCase = activeCase;
        tableModel.clear();
        exportButton.setEnabled(false);
        acceptBaselineButton.setEnabled(false);
        if (activeCase == null) {
            runScanButton.setEnabled(false);
            summaryLabel.setText("No case selected.");
        } else {
            runScanButton.setEnabled(true);
            summaryLabel.setText("Ready to scan: " + activeCase.getFolderPath());
        }
    }

    private void runScan() {
        if (activeCase == null) return;

        runScanButton.setEnabled(false);
        progressBar.setIndeterminate(true);
        tableModel.clear();
        summaryLabel.setText("Scanning...");

        new SwingWorker<Void, Void>() {
            private List<DiffEntry> diff;
            private List<Anomaly> anomalies;
            private long modified, added, deleted, unchanged;
            private int flaggedFiles, skippedFiles;

            @Override
            protected Void doInBackground() throws Exception {
                Path root = Path.of(activeCase.getFolderPath());
                ScanResult scanResult = new ScanEngine().scan(root, null);

                skippedFiles = scanResult.getSkipped().size();
                anomalies = new AnomalyDetector().detectAll(scanResult.getRecords().values());
                Map<String, String> flagReasons = new HashMap<>();
                lastScanRecords = scanResult.getRecords();
                for (Anomaly a : anomalies) {
                    flagReasons.merge(a.getFilePath(), a.getReason(),
                            (oldR, newR) -> oldR + "; " + newR);
                }

                flaggedFiles = flagReasons.size();

                Map<String, FileRecord> baseline = recordDAO.getBaseline(activeCase.getCaseId());
                diff = new BaselineComparator().compare(baseline, scanResult);

                modified = diff.stream().filter(d -> d.getChangeType() == ChangeType.MODIFIED).count();
                added = diff.stream().filter(d -> d.getChangeType() == ChangeType.NEW).count();
                deleted = diff.stream().filter(d -> d.getChangeType() == ChangeType.DELETED).count();
                unchanged = diff.stream().filter(d -> d.getChangeType() == ChangeType.UNCHANGED).count();

                int scanId = historyDAO.logScan(activeCase.getCaseId(), scanResult.getRecords().size(),
                        (int) modified, (int) added, (int) deleted, flaggedFiles);
                recordDAO.saveScanResult(activeCase.getCaseId(), scanId, scanResult.getRecords().values(), flagReasons, diff);

                // Build table rows here (off the EDT is fine, we only touch the model in done())
                buildRows(flagReasons);
                return null;
            }

            private List<ResultsTableModel.Row> rowsToShow;

            private void buildRows(Map<String, String> flagReasons) {
                rowsToShow = diff.stream()
                        .map(d -> {
                            FileRecord rec = d.getCurrentRecord() != null ? d.getCurrentRecord() : d.getBaselineRecord();
                            String flag = d.getChangeType() == ChangeType.SKIPPED
                                    ? "Could not verify: " + d.getSkipReason()
                                    : flagReasons.get(d.getFilePath());
                            return new ResultsTableModel.Row(d.getFilePath(), d.getChangeType(),
                                    rec != null ? rec.getSizeBytes() : 0, rec != null ? rec.getSha256() : "", flag);
                        })
                        .toList();
            }

            @Override
            protected void done() {
                try {
                    get(); // surfaces any exception from doInBackground
                    tableModel.setRows(rowsToShow);
                    lastDiff = diff;
                    lastAnomalies = anomalies;
                    exportButton.setEnabled(true);
                    acceptBaselineButton.setEnabled(true);
                    summaryLabel.setText(String.format(
                            "MODIFIED: %d, NEW: %d, DELETED: %d, UNCHANGED: %d, Flagged files: %d, Anomalies: %d, Skipped: %d%s",
                            modified, added, deleted, unchanged, flaggedFiles, anomalies.size(), skippedFiles,
                            skippedFiles > 0 ? " — Some files could not be read; scan results are incomplete." : ""));
                } catch (Exception e) {
                    Throwable cause = e.getCause() != null ? e.getCause() : e;
                    if (cause instanceof java.nio.file.NoSuchFileException) {
                        summaryLabel.setText("Scan failed: the folder no longer exists.");
                    } else if (cause instanceof java.io.IOException) {
                        summaryLabel.setText("Scan failed: could not read folder - " + cause.getMessage());
                    } else {
                        summaryLabel.setText("Scan failed: " + cause.getMessage());
                    }
                } finally {
                    progressBar.setIndeterminate(false);
                    runScanButton.setEnabled(true);
                }
            }
        }.execute();
    }

    private void exportReport() {
        if (lastDiff == null || activeCase == null) return;

        JFileChooser chooser = new JFileChooser();
        chooser.setSelectedFile(new File("forensic_report_case" + activeCase.getCaseId() + ".html"));
        int result = chooser.showSaveDialog(this);
        if (result != JFileChooser.APPROVE_OPTION) return;

        File file = chooser.getSelectedFile();

        try {
            new ReportExporter().export(activeCase, lastDiff, lastAnomalies, file.toPath());
            summaryLabel.setText("Report saved: " + file.getAbsolutePath());
        } catch (Exception e) {
            summaryLabel.setText("Export failed: " + e.getMessage());
        }
    }

        private void acceptAsBaseline() {
        if (activeCase == null || lastScanRecords == null) return;

        int confirm = JOptionPane.showConfirmDialog(this,
                "Make this scan the new baseline for future comparisons?\n\n"
                        + "The old baseline is not lost - it's still viewable in the\n"
                        + "History tab as a past scan.",
                "Confirm baseline update",
                JOptionPane.YES_NO_OPTION,
                JOptionPane.QUESTION_MESSAGE);
        if (confirm != JOptionPane.YES_OPTION) return;

        if (!AuthPrompt.confirmPassword(this, userDAO, currentUser.getUserId(), "accept this baseline")) {
            return;
        }

        acceptBaselineButton.setEnabled(false);

        new SwingWorker<Void, Void>() {
            @Override
            protected Void doInBackground() throws Exception {
                recordDAO.saveBaseline(activeCase.getCaseId(), lastScanRecords.values());
                auditLogDAO.log(currentUser.getUserId(), activeCase.getCaseId(), "ACCEPT_BASELINE",
                        "Accepted a rescan as the new baseline");
                return null;
            }

            @Override
            protected void done() {
                try {
                    get();
                    tableModel.clear();
                    exportButton.setEnabled(false);
                    acceptBaselineButton.setEnabled(false);
                    summaryLabel.setText("Baseline updated. Run a new scan to compare against it.");
                } catch (Exception e) {
                    Throwable cause = e.getCause() != null ? e.getCause() : e;
                    summaryLabel.setText("Failed to update baseline: " + cause.getMessage());
                    acceptBaselineButton.setEnabled(true);
                }
            }
        }.execute();
    }
}