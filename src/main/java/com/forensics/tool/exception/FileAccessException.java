package com.forensics.tool.exception;

/**
 * Thrown when a file cannot be read (locked, permission denied, delete mid-scan).
 * Carries the path so the scan engine knows which file failed.
*/

public class FileAccessException extends Exception {
    
    private final String filePath;

    public FileAccessException(String filePath, String message, Throwable cause) {
        super(message, cause);
        this.filePath = filePath;
    }

    public String getFilePath() {
        return filePath;
    }

}
