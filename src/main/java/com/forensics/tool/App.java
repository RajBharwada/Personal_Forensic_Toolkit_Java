package com.forensics.tool;

import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.List;
import java.util.stream.Stream;

import com.forensics.tool.engine.HashWorker;
import com.forensics.tool.engine.ScanEngine;
import com.forensics.tool.model.ScanResult;

/**
 * Entry point. For now: single-threaded proof of concept for
 * build order step 1 — walk a folder, hash every file, print results.
 * Threading, DB, and UI come in later steps.
 */
public class App 
{
    public static void main( String[] args ) throws Exception {
        if (args.length < 1) {
            System.out.println("Usage: java com.forensics.tool.Appp <folder-to-scan>");
            return;
        }

        Path root = Paths.get(args[0]);
        if (!Files.isDirectory(root)) {
            System.err.println("Not a valid directory: " + root);
            return;
        }

        // Warm-up pass (untimed) so the OS file cache doesn't favour whichever runs second
        runSequential(root);


        long t1 = System.currentTimeMillis();
        int seqCount = runSequential(root);
        long seqMs = System.currentTimeMillis() - t1;

        ScanEngine engine = new ScanEngine();
        long t2 = System.currentTimeMillis();
        ScanResult result = engine.scan(root, null);
        long parMs = System.currentTimeMillis() - t2;

        System.out.println("Sequential: " + seqCount + " files in " + seqMs + " ms");;
        System.out.println("Threaded (" + engine.getThreadCount() + " threads): "
                + result.getRecords().size() + " files in " + parMs + " ms");
        System.out.println("Skipped: " + result.getSkipped().size());

        if (result.getRecords().size() <= 20) {
            result.getRecords().values().forEach(System.out::println);
        }
    }

    private static int runSequential(Path root) throws Exception {
        int count = 0;
        try (Stream<Path> stream = Files.walk(root)) {
            List<Path> files = stream.filter(Files::isRegularFile).toList();
            for (Path file : files) {
                try {
                    new HashWorker(file).call();
                    count++;
                } catch (Exception ignored) {
                    // skipped files
                }
            }
        }
        return count;
    }
}
