package com.forensics.tool.exception;

/**
 * Thrown when a case ID does not exist or its stored data is unusable
 */

public class InvalidCaseException extends Exception {
    
    public InvalidCaseException(String message) {
        super(message);
    }
}
