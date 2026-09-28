package com.forensics.tool.model;

import java.time.Instant;

/*
 * Represents a single scanned file: its identity, hash, and metadata.
 * Immutable — a new FileRecord is created each time a file is hashed,
 * whether during baseline creation or a later rescan.
 */

public class FileRecord {
   
    private final String filePath;
    private final long sizeBytes;
    private final String sha265;
    private final Instant createdAt;
    private final Instant modifiedAt;
    private final Instant accessedAt;
    
    public FileRecord(String filePath, long sizeBytes, String sha256, 
                        Instant createdAt, Instant modifiedAt, Instant accessedAt) {
        
        this.filePath = filePath;
        this.sizeBytes = sizeBytes;
        this.sha265 = sha256;
        this.createdAt = createdAt;
        this.modifiedAt = modifiedAt;
        this.accessedAt = accessedAt;                  

    }

    public String getFilePath() {
        return filePath;
    }

    public long getSizeBytes() {
        return sizeBytes;
    }

    public String getSha256() {
        return sha265;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public Instant getModifiedAt() {
        return modifiedAt;
    }

    public Instant getAccessedAt() {
        return accessedAt;
    }

    @Override 
    public String toString() {
        return "FileRecord{" +
                "path='" + filePath + '\'' +
                ", size=" + sizeBytes +
                ", sha256='" + sha265 + '\'' +
                ", modifiedAt=" + modifiedAt +
                '}';
    }

}
