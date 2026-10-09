package com.forensics.tool.ui;

import com.forensics.tool.model.ChangeType;

import javax.swing.*;
import javax.swing.table.DefaultTableCellRenderer;
import java.awt.*;

/**
 * Colors each row by its change status: red = modified/flagged, green = new,
 * grey = deleted, amber = skipped, white = unchanged. Matches architecture.md section 1, point 5.
 */
public class StatusRowRenderer extends DefaultTableCellRenderer {

    private final ResultsTableModel model;

    public StatusRowRenderer(ResultsTableModel model) {
        this.model = model;
    }

    @Override
    public Component getTableCellRendererComponent(JTable table, Object value,
            boolean isSelected, boolean hasFocus, int row, int column) {

        Component c = super.getTableCellRendererComponent(table, value, isSelected, hasFocus, row, column);
        ResultsTableModel.Row r = model.getRow(row);

        Color bg;
        if (r.changeType == ChangeType.SKIPPED) {
            bg = new Color(255, 243, 205); // amber - could not verify
        } else if (r.flagReason != null) {
            bg = new Color(255, 205, 210); // red - anomaly flagged, wins over change status
        } else if (r.changeType == null) {
            bg = Color.WHITE;
        } else {
            bg = switch (r.changeType) {
                case MODIFIED -> new Color(255, 205, 210); // red
                case NEW -> new Color(200, 230, 201);      // green
                case DELETED -> new Color(224, 224, 224);  // grey
                case SKIPPED -> new Color(255, 243, 205);
                case UNCHANGED -> Color.WHITE;
            };
        }

        if (!isSelected) {
            c.setBackground(bg);
        }
        return c;
    }
}