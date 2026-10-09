package com.forensics.tool.ui;

import com.forensics.tool.model.ChangeType;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class ResultsTableModelTest {
    @Test
    void skippedRowShowsFailureWithoutPresentingBaselineMetadataAsVerified() {
        ResultsTableModel model = new ResultsTableModel();
        model.addRow(new ResultsTableModel.Row("unreadable", ChangeType.SKIPPED,
                123, "old-baseline-hash", "Could not verify: Access denied"));
        assertEquals("SKIPPED", model.getValueAt(0, 1));
        assertEquals("Could not verify", model.getValueAt(0, 2));
        assertEquals("Could not verify", model.getValueAt(0, 3));
        assertEquals("Could not verify: Access denied", model.getValueAt(0, 4));
    }
}
