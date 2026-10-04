package com.forensics.tool.model;

/**
 * One row of a diff: a file path plus how it changed between baseline and rescan.
 * baselineRecord or currentRecord may be null depending on changeType
 * (e.g. DELETED has no currentRecord, NEW has no baselineRecord).
 * SKIPPED has no currentRecord and may have no baselineRecord.
 */
public class DiffEntry {

    private final String filePath;
    private final ChangeType changeType;
    private final FileRecord baselineRecord;
    private final FileRecord currentRecord;

    private final String skipReason;

    public DiffEntry(String filePath, ChangeType changeType,
                      FileRecord baselineRecord, FileRecord currentRecord) {
        this(filePath, changeType, baselineRecord, currentRecord, null);
    }

    public DiffEntry(String filePath, ChangeType changeType,
                     FileRecord baselineRecord, FileRecord currentRecord, String skipReason) {
        this.skipReason = skipReason;
        this.filePath = filePath;
        this.changeType = changeType;
        this.baselineRecord = baselineRecord;
        this.currentRecord = currentRecord;
    }

    public String getSkipReason() { return skipReason; }

    public String getFilePath() { return filePath; }
    public ChangeType getChangeType() { return changeType; }
    public FileRecord getBaselineRecord() { return baselineRecord; }
    public FileRecord getCurrentRecord() { return currentRecord; }

    @Override
    public String toString() {
        return "[" + changeType + "] " + filePath;
    }
}