package com.forensics.tool.engine;

import java.io.IOException;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import com.forensics.tool.model.Anomaly;
import com.forensics.tool.model.FileRecord;
import com.forensics.tool.util.SignatureUtil;

/**
 * Runs forensic anomaly checks that are independent of any baseline comparison:
 * extension/signature mismatch, duplicate content, and suspicious timestamps.
 */
public class AnomalyDetector {

    public List<Anomaly> detectAll(Collection<FileRecord> records) {
        List<Anomaly> anomalies = new ArrayList<>();
        anomalies.addAll(checkSignatureMismatches(records));
        anomalies.addAll(checkDuplicates(records));
        anomalies.addAll(checkTimestampAnomalies(records));
        return anomalies;
    }

    /**
     * Flags files whose extension doesn't match what their content actually is.
     */
    public List<Anomaly> checkSignatureMismatches(Collection<FileRecord> records) {
        List<Anomaly> anomalies = new ArrayList<>();

        for (FileRecord r : records) {
            try {
                Path path = Paths.get(r.getFilePath());
                String realType = SignatureUtil.detectRealType(path);

                if (realType != null && !SignatureUtil.isExtensionValid(path, realType)) {
                    anomalies.add(new Anomaly(
                            r.getFilePath(),
                            Anomaly.Type.SIGNATURE_MISMATCH,
                            "File extension does not match detected type: " + realType
                    ));
                }
            } catch (IOException e) {
                // File became unreadable between scan and check; skip it silently,
                // the scan engine already logs inaccessible files separately.
            }
        }
        return anomalies;
    }

    /**
     * Flags files that share identical content (same SHA-256) with at least one other file.
     */
    public List<Anomaly> checkDuplicates(Collection<FileRecord> records) {
        List<Anomaly> anomalies = new ArrayList<>();

        Map<String, List<FileRecord>> byHash = new HashMap<>();
        for (FileRecord r : records) {
            byHash.computeIfAbsent(r.getSha256(), k -> new ArrayList<>()).add(r);
        }

        for (Map.Entry<String, List<FileRecord>> entry : byHash.entrySet()) {
            List<FileRecord> group = entry.getValue();
            if (group.size() > 1) {
                for (FileRecord r : group) {
                    anomalies.add(new Anomaly(
                            r.getFilePath(),
                            Anomaly.Type.DUPLICATE_CONTENT,
                            "Identical content to " + (group.size() - 1) + " other file(s)"
                    ));
                }
            }
        }
        return anomalies;
    }

    /**
     * Flags files where the modified time is earlier than the created time
     * (a classic sign of timestamp tampering), or where a file's modified
     * time is a statistical outlier compared to the rest of the batch.
     */
    public List<Anomaly> checkTimestampAnomalies(Collection<FileRecord> records) {
        List<Anomaly> anomalies = new ArrayList<>();
        if (records.isEmpty()) {
            return anomalies;
        }

        for (FileRecord r : records) {
            if (r.getModifiedAt().isBefore(r.getCreatedAt())) {
                anomalies.add(new Anomaly(
                        r.getFilePath(),
                        Anomaly.Type.TIMESTAMP_ANOMALY,
                        "Modified time is earlier than created time"
                ));
            }
        }

        // Outlier check: flag files whose modified time is far from the batch average.
        // Simple approach for a student project - not a statistical z-score,
        // just "more than 5 years away from the median modified time".
        List<Instant> modTimes = records.stream().map(FileRecord::getModifiedAt).sorted().toList();
        Instant median = modTimes.get(modTimes.size() / 2);
        Duration threshold = Duration.ofDays(365 * 5);

        for (FileRecord r : records) {
            Duration diff = Duration.between(median, r.getModifiedAt()).abs();
            if (diff.compareTo(threshold) > 0) {
                anomalies.add(new Anomaly(
                        r.getFilePath(),
                        Anomaly.Type.TIMESTAMP_ANOMALY,
                        "Modified time is unusually far (" + diff.toDays() + " days) from the rest of the batch"
                ));
            }
        }

        return anomalies;
    }
}