package com.forensics.tool.ui;

import com.forensics.tool.model.Case;

/**
 * Notifies other panels when a case becomes active (created or loaded),
 * so ScanResultsPanel and HistoryPanel know which case to work with.
 */
public interface CaseSelectedListener {
    void onCaseSelected(Case activeCase);
}