package com.forensics.tool.exception;

/**
 * Signals that a rescanned file's hash differs from its baseline.
 * Used internally by BaselineComparator as a flagging signal, not a hard error -
 * a MODIFIED file doesn't stop the scan.
 */
public class HashMismatchException extends Exception {

    private final String filePath;
    private final String baselineHash;
    private final String currentHash;

    public HashMismatchException(String filePath, String baselineHash, String currentHash) {
        super("Hash mismatch for " + filePath);
        this.filePath = filePath;
        this.baselineHash = baselineHash;
        this.currentHash = currentHash;
    }

    public String getFilePath() { return filePath; }
    public String getBaselineHash() { return baselineHash; }
    public String getCurrentHash() { return currentHash; }
}