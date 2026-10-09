package com.forensics.tool.ui;

import java.awt.BorderLayout;
import java.awt.Dialog;
import java.util.List;
import java.util.Map;

import javax.swing.BorderFactory;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.SwingUtilities;
import javax.swing.SwingWorker;

import com.forensics.tool.dao.FileRecordDAO;
import com.forensics.tool.dao.ScanHistoryDAO;
import com.forensics.tool.dao.ScanHistoryDAO.ScanSummary;
import com.forensics.tool.dao.ScanHistoryDAO.ScanEntry;
import com.forensics.tool.model.Case;
import com.forensics.tool.model.ChangeType;
import com.forensics.tool.model.FileRecord;

public class HistoryPanel extends JPanel {

    private final ScanHistoryDAO historyDAO = new ScanHistoryDAO();
    private final FileRecordDAO recordDAO = new FileRecordDAO();

    private final HistorySummaryTableModel tableModel = new HistorySummaryTableModel();
    private final JTable table = new JTable(tableModel);
    private final JLabel infoLabel = new JLabel("Select a case to view its scan history.");

    private Case activeCase;

    public HistoryPanel() {
        setLayout(new BorderLayout());
        add(infoLabel, BorderLayout.NORTH);
        add(new JScrollPane(table), BorderLayout.CENTER);
        table.setRowHeight(28);

        table.addMouseListener(new java.awt.event.MouseAdapter() {
            @Override
            public void mouseClicked(java.awt.event.MouseEvent e) {
                if (e.getClickCount() == 2) {
                    showScanDetail();
                }
            }
        });

        JLabel hint = new JLabel("Double-click a scan to view its full file list.");
        hint.setBorder(BorderFactory.createEmptyBorder(4, 8, 4, 8));
        add(hint, BorderLayout.SOUTH);
    }

    public void setActiveCase(Case activeCase) {
        this.activeCase = activeCase;
        if (activeCase == null) {
            infoLabel.setText("Select a case to view its scan history.");
            tableModel.setRows(java.util.List.of());
        } else {
            infoLabel.setText("History for: " + activeCase.getCaseName());
            refresh();
        }
    }

    private void refresh() {
        if (activeCase == null) return;

        new SwingWorker<List<ScanSummary>, Void>() {
            @Override
            protected List<ScanSummary> doInBackground() throws Exception {
                return historyDAO.getHistory(activeCase.getCaseId());
            }

            @Override
            protected void done() {
                try {
                    tableModel.setRows(get());
                } catch (Exception e) {
                    Throwable cause = e.getCause() != null ? e.getCause() : e;
                    infoLabel.setText("Error loading history: " + cause.getMessage());
                }
            }
        }.execute();
    }

    private void showScanDetail() {
        int row = table.getSelectedRow();
        if (row < 0) return;
        int scanId = tableModel.getRow(row).scanId;

        new SwingWorker<List<ResultsTableModel.Row>, Void>() {
            @Override
            protected List<ResultsTableModel.Row> doInBackground() throws Exception {
                Map<String, String> flags = recordDAO.getScanFlags(scanId);
                List<ScanEntry> entries = historyDAO.getScanEntries(scanId);
                if (!entries.isEmpty()) {
                    return entries.stream().map(entry -> new ResultsTableModel.Row(
                            entry.filePath(), entry.changeType(), entry.sizeBytes(), entry.sha256(),
                            entry.changeType() == ChangeType.SKIPPED
                                    ? "Could not verify: " + entry.skipReason()
                                    : flags.get(entry.filePath()))).toList();
                }

                // Older scans have no saved outcomes; do not infer status from today's baseline.
                List<FileRecord> records = recordDAO.getScanRecords(scanId);

                return records.stream()
                        .map(r -> new ResultsTableModel.Row(
                                r.getFilePath(), null, r.getSizeBytes(), r.getSha256(),
                                flags.get(r.getFilePath())))
                        .toList();
            }

            @Override
            protected void done() {
                try {
                    List<ResultsTableModel.Row> rows = get();
                    ResultsTableModel detailModel = new ResultsTableModel();
                    detailModel.setRows(rows);

                    JTable detailTable = new JTable(detailModel);
                    detailTable.setDefaultRenderer(Object.class, new StatusRowRenderer(detailModel));

                    JDialog dialog = new JDialog(
                            SwingUtilities.getWindowAncestor(HistoryPanel.this),
                            "Scan #" + scanId + " details",
                            Dialog.ModalityType.MODELESS);
                    dialog.setSize(800, 500);
                    dialog.setLocationRelativeTo(HistoryPanel.this);
                    dialog.add(new JScrollPane(detailTable), BorderLayout.CENTER);
                    long skipped = rows.stream().filter(r -> r.changeType == ChangeType.SKIPPED).count();
                    boolean legacy = rows.stream().anyMatch(r -> r.changeType == null);
                    dialog.add(new JLabel(legacy
                            ? "Older scan: per-file statuses and skipped details were not recorded."
                            : "Skipped: " + skipped + (skipped > 0
                                    ? " — Some files could not be verified; scan results are incomplete." : "")),
                            BorderLayout.SOUTH);
                    dialog.setVisible(true);
                } catch (Exception e) {
                    Throwable cause = e.getCause() != null ? e.getCause() : e;
                    JOptionPane.showMessageDialog(HistoryPanel.this,
                            "Error loading scan detail: " + cause.getMessage(),
                            "Error", JOptionPane.ERROR_MESSAGE);
                }
            }
        }.execute();
    }
}