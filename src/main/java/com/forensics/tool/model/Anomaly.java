package com.forensics.tool.model;

/**
 * One flagged anomaly on a file: what kind, and a human-readable reason.
 */
public class Anomaly {

    public enum Type {
        SIGNATURE_MISMATCH,
        DUPLICATE_CONTENT,
        TIMESTAMP_ANOMALY
    }

    private final String filePath;
    private final Type type;
    private final String reason;

    public Anomaly(String filePath, Type type, String reason) {
        this.filePath = filePath;
        this.type = type;
        this.reason = reason;
    }

    public String getFilePath() { return filePath; }
    public Type getType() { return type; }
    public String getReason() { return reason; }

    @Override
    public String toString() {
        return "[" + type + "] " + filePath + " - " + reason;
    }
}