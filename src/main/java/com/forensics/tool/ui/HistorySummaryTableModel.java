package com.forensics.tool.ui;

import com.forensics.tool.dao.ScanHistoryDAO.ScanSummary;

import javax.swing.table.AbstractTableModel;
import java.util.ArrayList;
import java.util.List;

public class HistorySummaryTableModel extends AbstractTableModel {

    private static final String[] COLUMNS =
            {"Scan ID", "Time", "Scanned", "Modified", "New", "Deleted", "Flagged"};

    private final List<ScanSummary> rows = new ArrayList<>();

    public void setRows(List<ScanSummary> newRows) {
        rows.clear();
        rows.addAll(newRows);
        fireTableDataChanged();
    }

    public ScanSummary getRow(int index) {
        return rows.get(index);
    }

    @Override
    public int getRowCount() { return rows.size(); }

    @Override
    public int getColumnCount() { return COLUMNS.length; }

    @Override
    public String getColumnName(int col) { return COLUMNS[col]; }

    @Override
    public Object getValueAt(int row, int col) {
        ScanSummary s = rows.get(row);
        return switch (col) {
            case 0 -> s.scanId;
            case 1 -> s.scanTime;
            case 2 -> s.filesScanned;
            case 3 -> s.filesModified;
            case 4 -> s.filesNew;
            case 5 -> s.filesDeleted;
            case 6 -> s.filesFlagged;
            default -> "";
        };
    }
}