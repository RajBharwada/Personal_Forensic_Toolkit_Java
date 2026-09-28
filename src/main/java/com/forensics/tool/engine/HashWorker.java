package com.forensics.tool.engine;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.attribute.BasicFileAttributes;
import java.security.NoSuchAlgorithmException;
import java.util.concurrent.Callable;

import com.forensics.tool.exception.FileAccessException;
import com.forensics.tool.model.FileRecord;
import com.forensics.tool.util.HashUtil;

/**
 * One unit of work for the thread pool: hash a single file and read its metadata.
 */

public class HashWorker implements Callable<FileRecord> {
    
    private final Path path;

    public HashWorker(Path path) {
        this.path = path;
    }

    @Override 
    public FileRecord call() throws FileAccessException {
        try {
            BasicFileAttributes attrs = Files.readAttributes(path, BasicFileAttributes.class);
            String hash = HashUtil.sha256(path);

            return new FileRecord(
                path.toString(),
                attrs.size(),
                hash, 
                attrs.creationTime().toInstant(), 
                attrs.lastModifiedTime().toInstant(),
                attrs.lastAccessTime().toInstant()
            );
        } catch (IOException | NoSuchAlgorithmException e) {
            throw new FileAccessException(path.toString(), "Cannot read files: " + e.getMessage(), e);
        }
    }

}
