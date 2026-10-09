package com.forensics.tool.engine;

import com.forensics.tool.model.Anomaly;
import com.forensics.tool.model.FileRecord;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Instant;
import java.time.Duration;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.*;

class AnomalyDetectorTest {
    @TempDir
    Path tempDir;
    private final AnomalyDetector detector = new AnomalyDetector();
    private final Instant time = Instant.parse("2020-01-01T00:00:00Z");

    private FileRecord record(String path, String hash, Instant created, Instant modified) {
        return new FileRecord(path, 4, hash, created, modified, modified);
    }

    @Test
    void flagsEachDuplicateButNotUniqueContent() {
        List<Anomaly> anomalies = detector.checkDuplicates(List.of(
                record("a", "same", time, time), record("b", "same", time, time),
                record("c", "unique", time, time)));
        assertEquals(2, anomalies.size());
        assertEquals(Set.of("a", "b"), anomalies.stream()
                .map(Anomaly::getFilePath).collect(Collectors.toSet()));
        assertTrue(anomalies.stream().allMatch(a -> a.getType() == Anomaly.Type.DUPLICATE_CONTENT));
    }

    @Test
    void flagsIncorrectExtensionButAcceptsCorrectAndUnknownSignatures() throws Exception {
        byte[] pngHeader = {(byte) 0x89, 0x50, 0x4e, 0x47};
        Path disguised = Files.write(tempDir.resolve("image.txt"), pngHeader);
        Path valid = Files.write(tempDir.resolve("image.png"), pngHeader);
        Path unknown = Files.writeString(tempDir.resolve("plain.txt"), "plain text");
        List<Anomaly> anomalies = detector.checkSignatureMismatches(List.of(
                record(disguised.toString(), "a", time, time),
                record(valid.toString(), "b", time, time),
                record(unknown.toString(), "c", time, time)));
        assertEquals(1, anomalies.size());
        assertEquals(disguised.toString(), anomalies.get(0).getFilePath());
        assertEquals(Anomaly.Type.SIGNATURE_MISMATCH, anomalies.get(0).getType());
    }

    @Test
    void flagsModifiedTimeBeforeCreation() {
        List<Anomaly> anomalies = detector.checkTimestampAnomalies(List.of(
                record("suspicious", "a", time, time.minusSeconds(1)),
                record("normal", "b", time, time)));
        assertEquals(1, anomalies.size());
        assertEquals("suspicious", anomalies.get(0).getFilePath());
        assertEquals(Anomaly.Type.TIMESTAMP_ANOMALY, anomalies.get(0).getType());
    }

    @Test
    void flagsTimesBeyondFiveYearsButAcceptsThreshold() {
        Duration threshold = Duration.ofDays(365 * 5);
        List<Anomaly> anomalies = detector.checkTimestampAnomalies(List.of(
                record("normal-a", "a", time, time),
                record("normal-b", "b", time, time),
                record("normal-c", "c", time, time),
                record("boundary", "d", time, time.plus(threshold)),
                record("outlier", "e", time, time.plus(threshold).plusSeconds(1))));
        assertEquals(1, anomalies.size());
        assertEquals("outlier", anomalies.get(0).getFilePath());
    }

    @Test
    void emptyScanHasNoAnomalies() {
        assertTrue(detector.detectAll(List.of()).isEmpty());
    }
}
