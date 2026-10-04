package com.forensics.tool.dao;

import com.forensics.tool.engine.BaselineComparator;
import com.forensics.tool.model.ChangeType;
import com.forensics.tool.model.DiffEntry;
import com.forensics.tool.model.FileRecord;
import com.forensics.tool.model.ScanResult;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;
import java.sql.Connection;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.*;

class ScanPersistenceTest {
    @TempDir
    Path tempDir;
    private String dbUrl;
    private FileRecordDAO records;
    private ScanHistoryDAO history;

    @BeforeEach
    void createDatabase() throws Exception {
        dbUrl = "jdbc:sqlite:" + tempDir.resolve("history.db");
        try (Connection conn = DatabaseManager.getConnection(dbUrl)) {
            DatabaseManager.initSchema(conn);
            try (Statement st = conn.createStatement()) {
                st.executeUpdate("INSERT INTO cases (case_id, case_name, folder_path) VALUES (1, 'Test', '/test')");
            }
        }
        records = new FileRecordDAO(dbUrl);
        history = new ScanHistoryDAO(dbUrl);
    }

    private FileRecord record(String path, String hash) {
        Instant time = Instant.parse("2020-01-01T00:00:00Z");
        return new FileRecord(path, 123, hash, time, time, time);
    }

    private int save(Map<String, FileRecord> baseline, ScanResult scan, Map<String, String> flags)
            throws SQLException {
        int id = history.logScan(1, scan.getRecords().size(), 0, 0, 0, flags.size());
        List<DiffEntry> diff = new BaselineComparator().compare(baseline, scan);
        records.saveScanResult(1, id, scan.getRecords().values(), flags, diff);
        return id;
    }

    @Test
    void savesSkippedPathsAndReasonsInDedicatedRows() throws Exception {
        int id = save(Map.of(), new ScanResult(Map.of(), Map.of(
                "unreadable", "Access denied", "vanished", "Cannot read file")), Map.of());
        try (Connection conn = DatabaseManager.getConnection(dbUrl);
             var ps = conn.prepareStatement("SELECT * FROM scan_entries WHERE scan_id = ? AND file_path = ?")) {
            ps.setInt(1, id);
            ps.setString(2, "unreadable");
            try (var rs = ps.executeQuery()) {
                assertTrue(rs.next());
                assertEquals(id, rs.getInt("scan_id"));
                assertEquals("SKIPPED", rs.getString("change_type"));
                assertEquals("Access denied", rs.getString("skip_reason"));
                assertNull(rs.getObject("sha256"));
                assertNull(rs.getObject("size_bytes"));
            }
        }
        assertTrue(records.getScanRecords(id).isEmpty());
    }

    @Test
    void loadsSkippedEntriesAfterReopeningDatabaseAndKeepsScansSeparate() throws Exception {
        int first = save(Map.of("locked", record("locked", "baseline")),
                new ScanResult(Map.of(), Map.of("locked", "Permission denied")), Map.of());
        int second = save(Map.of(), new ScanResult(Map.of(), Map.of("other", "I/O error")), Map.of());
        ScanHistoryDAO reopened = new ScanHistoryDAO(dbUrl);
        var entries = reopened.getScanEntries(first);
        assertEquals(1, entries.size());
        assertEquals("locked", entries.get(0).filePath());
        assertEquals(ChangeType.SKIPPED, entries.get(0).changeType());
        assertEquals("Permission denied", entries.get(0).skipReason());
        assertEquals("other", reopened.getScanEntries(second).get(0).filePath());
    }

    @Test
    void mixedScanPreservesAllStatusesAndNormalRecordsAcrossBaselineChanges() throws Exception {
        Map<String, FileRecord> baseline = Map.of(
                "modified", record("modified", "old"), "same", record("same", "same"),
                "deleted", record("deleted", "deleted-hash"), "locked", record("locked", "locked"));
        Map<String, FileRecord> current = Map.of(
                "modified", record("modified", "updated"), "same", record("same", "same"),
                "new", record("new", "new-hash"));
        records.saveBaseline(1, baseline.values());
        int id = save(baseline, new ScanResult(current, Map.of("locked", "Access denied")),
                Map.of("modified", "Anomaly reason"));
        records.saveBaseline(1, current.values());
        var entries = history.getScanEntries(id).stream().collect(Collectors.toMap(
                ScanHistoryDAO.ScanEntry::filePath, Function.identity()));
        assertEquals(5, entries.size());
        assertEquals(ChangeType.MODIFIED, entries.get("modified").changeType());
        assertEquals(ChangeType.NEW, entries.get("new").changeType());
        assertEquals(ChangeType.DELETED, entries.get("deleted").changeType());
        assertEquals("deleted-hash", entries.get("deleted").sha256());
        assertEquals(123, entries.get("deleted").sizeBytes());
        assertEquals(ChangeType.UNCHANGED, entries.get("same").changeType());
        assertEquals(ChangeType.SKIPPED, entries.get("locked").changeType());
        assertEquals("Access denied", entries.get("locked").skipReason());
        var loaded = records.getScanRecords(id).stream().collect(Collectors.toMap(
                FileRecord::getFilePath, Function.identity()));
        assertEquals(current.keySet(), loaded.keySet());
        assertEquals("updated", loaded.get("modified").getSha256());
        assertEquals(current.get("same").getModifiedAt(), loaded.get("same").getModifiedAt());
        assertEquals(Map.of("modified", "Anomaly reason"), records.getScanFlags(id));
    }

    @Test
    void historyWithoutSkippedFilesRetainsNormalStatuses() throws Exception {
        FileRecord same = record("same", "hash");
        int id = save(Map.of("same", same), new ScanResult(Map.of("same", same), Map.of()), Map.of());
        assertEquals(1, history.getHistory(1).size());
        assertEquals(1, history.getScan(id).filesScanned);
        assertEquals(ChangeType.UNCHANGED, history.getScanEntries(id).get(0).changeType());
        assertNull(history.getScanEntries(id).get(0).skipReason());
        assertEquals(1, records.getScanRecords(id).size());
    }

    @Test
    void failedOutcomeInsertRollsBackNormalRecordsToo() throws Exception {
        int id = history.logScan(1, 1, 0, 1, 0, 0);
        FileRecord normal = record("normal", "hash");
        // A skipped entry without its required error reason must fail, not lose the reason silently.
        assertThrows(SQLException.class, () -> records.saveScanResult(1, id, List.of(normal), Map.of(),
                List.of(new DiffEntry("normal", ChangeType.NEW, null, normal),
                        new DiffEntry("locked", ChangeType.SKIPPED, null, null))));
        assertTrue(records.getScanRecords(id).isEmpty());
        assertTrue(history.getScanEntries(id).isEmpty());
    }

    @Test
    void additiveMigrationKeepsLegacyScansAndCanRunRepeatedly() throws Exception {
        int id = history.logScan(1, 1, 0, 1, 0, 0);
        records.saveScanResult(1, id, List.of(record("legacy", "hash")), Map.of());
        try (Connection conn = DatabaseManager.getConnection(dbUrl)) {
            try (Statement st = conn.createStatement()) {
                st.execute("DROP TABLE scan_entries");
            }
            DatabaseManager.initSchema(conn);
            DatabaseManager.initSchema(conn);
        }
        assertEquals(1, history.getHistory(1).size());
        assertEquals("legacy", records.getScanRecords(id).get(0).getFilePath());
        assertTrue(history.getScanEntries(id).isEmpty());
    }

    @Test
    void deletingScanHistoryCascadesToSavedEntries() throws Exception {
        int id = save(Map.of(), new ScanResult(Map.of(), Map.of("locked", "Access denied")), Map.of());
        try (Connection conn = DatabaseManager.getConnection(dbUrl);
             var ps = conn.prepareStatement("DELETE FROM scan_history WHERE scan_id = ?")) {
            ps.setInt(1, id);
            ps.executeUpdate();
        }
        assertTrue(history.getScanEntries(id).isEmpty());
    }
}
