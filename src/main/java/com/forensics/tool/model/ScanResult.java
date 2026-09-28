package com.forensics.tool.model;

import java.util.Map;

/**
 * Outcome of one scan: successfully hashed files, plus files that had to be skipped.
 */

public class ScanResult {
    
    private final Map<String, FileRecord> records;  // path -> record
    private final Map<String, String> skipped;      // path -> reason

    public ScanResult(Map<String, FileRecord> records, Map<String, String> skipped) {
        this.records = records;
        this.skipped = skipped;
    }

    public Map<String, FileRecord> getRecords() {
        return records;
    }

    public Map<String, String> getSkipped() {
        return skipped;
    }

}
