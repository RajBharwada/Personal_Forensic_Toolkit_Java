package com.forensics.tool.engine;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletionService;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorCompletionService;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.function.Consumer;
import java.util.stream.Stream;

import com.forensics.tool.exception.FileAccessException;
import com.forensics.tool.model.FileRecord;
import com.forensics.tool.model.ScanResult;

/**
 * Walks a folder and hashes every file in parallel using a fixed thread pool.
 */

public class ScanEngine {

    private final int threadCount;

    public ScanEngine() {
        this(Runtime.getRuntime().availableProcessors());
    }

    public ScanEngine(int threadCount) {
        this.threadCount = threadCount;
    }

    /**
     * @param onFileDone optional callback fired as each file finishes (the UI will
     *                   use this later for the progress bar); may be null
     */

    public ScanResult scan(Path root, Consumer<FileRecord> onFileDone)
            throws IOException, InterruptedException {
        
        List<Path> files;
        try (Stream<Path> stream = Files.walk(root)) {
            files = stream.filter(Files::isRegularFile).toList();
        }

        Map<String, FileRecord> records = new ConcurrentHashMap<>();
        Map<String, String> skipped = new ConcurrentHashMap<>();

        ExecutorService pool = Executors.newFixedThreadPool(threadCount);
        CompletionService<FileRecord> completion = new ExecutorCompletionService<>(pool);

        try {
            for (Path file : files) {
                completion.submit(new HashWorker(file));
            }

            // Collect results in the order they INISH, not the order submitted
            for (int i = 0; i < files.size(); i++) {
                try {
                    FileRecord record = completion.take().get();
                    records.put(record.getFilePath(), record);
                    if (onFileDone != null) {
                        onFileDone.accept(record);
                    }
                } catch (ExecutionException e) {
                    if (e.getCause() instanceof FileAccessException fae) {
                        skipped.put(fae.getFilePath(), fae.getMessage());
                    } else {
                        skipped.put("unknown", String.valueOf(e.getCause()));
                    }
                }
            }
        } finally {
            pool.shutdown();
        }

        return new ScanResult(records, skipped);
    }

    public int getThreadCount() {
        return threadCount;
    }
}
