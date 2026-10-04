package com.forensics.tool.engine;

import com.forensics.tool.model.*;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.*;

class BaselineComparatorTest {
    private FileRecord record(String path, String hash) {
        Instant time = Instant.parse("2020-01-01T00:00:00Z");
        return new FileRecord(path, 3, hash, time, time, time);
    }

    @Test
    void classifiesAllChangesAndPreservesRecords() {
        FileRecord old = record("modified", "old");
        FileRecord updated = record("modified", "new");
        FileRecord removed = record("deleted", "removed");
        FileRecord added = record("new", "added");
        FileRecord same = record("unchanged", "same");
        Map<String, DiffEntry> diff = new BaselineComparator().compare(
                Map.of("modified", old, "deleted", removed, "unchanged", same),
                new ScanResult(Map.of("modified", updated, "new", added, "unchanged", same), Map.of()))
                .stream().collect(Collectors.toMap(DiffEntry::getFilePath, Function.identity()));

        assertEquals(4, diff.size());
        assertEquals(ChangeType.MODIFIED, diff.get("modified").getChangeType());
        assertSame(old, diff.get("modified").getBaselineRecord());
        assertSame(updated, diff.get("modified").getCurrentRecord());
        assertEquals(ChangeType.NEW, diff.get("new").getChangeType());
        assertNull(diff.get("new").getBaselineRecord());
        assertSame(added, diff.get("new").getCurrentRecord());
        assertEquals(ChangeType.DELETED, diff.get("deleted").getChangeType());
        assertSame(removed, diff.get("deleted").getBaselineRecord());
        assertNull(diff.get("deleted").getCurrentRecord());
        assertEquals(ChangeType.UNCHANGED, diff.get("unchanged").getChangeType());
    }

    @Test
    void absentBaselineFileIsDeleted() {
        FileRecord baseline = record("missing", "old");
        DiffEntry entry = new BaselineComparator().compare(Map.of("missing", baseline),
                new ScanResult(Map.of(), Map.of())).get(0);
        assertEquals(ChangeType.DELETED, entry.getChangeType());
        assertSame(baseline, entry.getBaselineRecord());
        assertNull(entry.getCurrentRecord());
    }

    @Test
    void skippedBaselineFileIsNotDeletedAndPreservesFailureReason() {
        FileRecord baseline = record("unreadable", "old");
        DiffEntry entry = new BaselineComparator().compare(Map.of("unreadable", baseline),
                new ScanResult(Map.of(), Map.of("unreadable", "Access denied"))).get(0);
        assertEquals(ChangeType.SKIPPED, entry.getChangeType());
        assertSame(baseline, entry.getBaselineRecord());
        assertNull(entry.getCurrentRecord());
        assertEquals("Access denied", entry.getSkipReason());
    }

    @Test
    void skippedFileWithoutBaselineIsAlsoExplicit() {
        DiffEntry entry = new BaselineComparator().compare(Map.of(),
                new ScanResult(Map.of(), Map.of("unreadable", "Access denied"))).get(0);
        assertEquals("unreadable", entry.getFilePath());
        assertEquals(ChangeType.SKIPPED, entry.getChangeType());
        assertNull(entry.getBaselineRecord());
        assertNull(entry.getCurrentRecord());
    }

    @Test
    void emptyScansHaveNoChanges() {
        assertTrue(new BaselineComparator().compare(Map.of(), Map.of()).isEmpty());
    }
}
