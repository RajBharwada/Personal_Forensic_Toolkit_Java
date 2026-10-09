package com.forensics.tool.ui;

import java.util.ArrayList;
import java.util.List;

import javax.swing.table.AbstractTableModel;

import com.forensics.tool.model.ChangeType;

/**
 * Backs the results JTable. Each row is one file, with its change status
 * and whether it was flagged by the anomaly detector.
 */
public class ResultsTableModel extends AbstractTableModel {

    private static final String[] COLUMNS = {"File", "Status", "Size", "SHA-256", "Flagged"};

    public static class Row {
        final String filePath;
        final ChangeType changeType;
        final long sizeBytes;
        final String sha256;
        final String flagReason; // null if not flagged

        public Row(String filePath, ChangeType changeType, long sizeBytes, String sha256, String flagReason) {
            this.filePath = filePath;
            this.changeType = changeType;
            this.sizeBytes = sizeBytes;
            this.sha256 = sha256;
            this.flagReason = flagReason;
        }
    }

    private final List<Row> rows = new ArrayList<>();

    public void clear() {
        rows.clear();
        fireTableDataChanged();
    }

    public void addRow(Row row) {
        rows.add(row);
        int index = rows.size() - 1;
        fireTableRowsInserted(index, index);
    }

    public void setRows(List<Row> newRows) {
        rows.clear();
        rows.addAll(newRows);
        fireTableDataChanged();
    }

    public Row getRow(int index) {
        return rows.get(index);
    }

    @Override
    public int getRowCount() {
        return rows.size();
    }

    @Override
    public int getColumnCount() {
        return COLUMNS.length;
    }

    @Override
    public String getColumnName(int col) {
        return COLUMNS[col];
    }

    @Override
    public Object getValueAt(int rowIndex, int col) {
        Row r = rows.get(rowIndex);
        return switch (col) {
            case 0 -> r.filePath;
            case 1 -> r.changeType != null ? r.changeType.name() : "-";
            case 2 -> r.changeType == ChangeType.SKIPPED ? "Could not verify" : r.sizeBytes + " bytes";
            case 3 -> r.changeType == ChangeType.SKIPPED ? "Could not verify" : r.sha256.substring(0, Math.min(12, r.sha256.length())) + "...";
            case 4 -> r.flagReason != null ? r.flagReason : "";
            default -> "";
        };
    }
}