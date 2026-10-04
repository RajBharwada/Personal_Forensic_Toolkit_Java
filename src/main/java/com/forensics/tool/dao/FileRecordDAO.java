package com.forensics.tool.dao;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.Instant;
import java.util.Collection;
import java.util.HashMap;
import java.util.Map;
import java.util.List;

import com.forensics.tool.model.FileRecord;
import com.forensics.tool.model.DiffEntry;

public class FileRecordDAO {
    private final String dbUrl;

    public FileRecordDAO() {
        this(DatabaseManager.DB_URL);
    }

    FileRecordDAO(String dbUrl) {
        this.dbUrl = dbUrl;
    }

    /**
     * Stores a baseline for a case. Any earlier baseline for that case is replaced.
     * Runs as a single transaction: either every record is saved, or none are.
     */
    public void saveBaseline(int caseId, Collection<FileRecord> records) throws SQLException {
        String deleteSql = "DELETE FROM file_records WHERE case_id = ? AND scan_id IS NULL";
        String insertSql = """
                INSERT INTO file_records
                    (case_id, scan_id, file_path, size_bytes, sha256, created_at, modified_at, accessed_at)
                VALUES (?, NULL, ?, ?, ?, ?, ?, ?)
                """;

        try (Connection conn = DatabaseManager.getConnection(dbUrl)) {
            conn.setAutoCommit(false);
            try (PreparedStatement del = conn.prepareStatement(deleteSql);
                 PreparedStatement ins = conn.prepareStatement(insertSql)) {

                del.setInt(1, caseId);
                del.executeUpdate();

                for (FileRecord r : records) {
                    ins.setInt(1, caseId);
                    ins.setString(2, r.getFilePath());
                    ins.setLong(3, r.getSizeBytes());
                    ins.setString(4, r.getSha256());
                    ins.setString(5, r.getCreatedAt().toString());
                    ins.setString(6, r.getModifiedAt().toString());
                    ins.setString(7, r.getAccessedAt().toString());
                    ins.addBatch();
                }
                ins.executeBatch();
                conn.commit();
            } catch (SQLException e) {
                conn.rollback();
                throw e;
            }
        }
    }

    /**
     * Loads the baseline for a case as path -> record, ready for the diff engine.
     */
    public Map<String, FileRecord> getBaseline(int caseId) throws SQLException {
        String sql = "SELECT * FROM file_records WHERE case_id = ? AND scan_id IS NULL";
        Map<String, FileRecord> baseline = new HashMap<>();

        try (Connection conn = DatabaseManager.getConnection(dbUrl);
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setInt(1, caseId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    FileRecord r = new FileRecord(
                            rs.getString("file_path"),
                            rs.getLong("size_bytes"),
                            rs.getString("sha256"),
                            Instant.parse(rs.getString("created_at")),
                            Instant.parse(rs.getString("modified_at")),
                            Instant.parse(rs.getString("accessed_at"))
                    );
                    baseline.put(r.getFilePath(), r);
                }
            }
        }
        return baseline;
    }

        /**
     * Stores the file records for one rescan, tagged with its scan_id,
     * and marks flagged files with their anomaly reasons.
     */
    public void saveScanResult(int caseId, int scanId, Collection<FileRecord> records,
                                Map<String, String> flagReasons) throws SQLException {
        saveScanResult(caseId, scanId, records, flagReasons, List.of());
    }

    /** Saves normal records and historical comparison outcomes atomically. */
    public void saveScanResult(int caseId, int scanId, Collection<FileRecord> records,
                               Map<String, String> flagReasons, List<DiffEntry> diff) throws SQLException {
        String insertSql = """
                INSERT INTO file_records
                    (case_id, scan_id, file_path, size_bytes, sha256, created_at, modified_at, accessed_at, flagged, flag_reason)
                VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
                """;

        try (Connection conn = DatabaseManager.getConnection(dbUrl)) {
            conn.setAutoCommit(false);
            try (PreparedStatement ins = conn.prepareStatement(insertSql)) {

                for (FileRecord r : records) {
                    String reason = flagReasons.get(r.getFilePath());

                    ins.setInt(1, caseId);
                    ins.setInt(2, scanId);
                    ins.setString(3, r.getFilePath());
                    ins.setLong(4, r.getSizeBytes());
                    ins.setString(5, r.getSha256());
                    ins.setString(6, r.getCreatedAt().toString());
                    ins.setString(7, r.getModifiedAt().toString());
                    ins.setString(8, r.getAccessedAt().toString());
                    ins.setBoolean(9, reason != null);
                    ins.setString(10, reason);
                    ins.addBatch();
                }
                ins.executeBatch();
                ScanHistoryDAO.saveEntries(conn, scanId, diff);
                conn.commit();
            } catch (SQLException e) {
                conn.rollback();
                throw e;
            }
        }
    }

        /**
     * Loads the file records saved for one specific scan (by scan_id),
     * for viewing that scan's results later from HistoryPanel.
     */
    public java.util.List<FileRecord> getScanRecords(int scanId) throws SQLException {
        String sql = "SELECT * FROM file_records WHERE scan_id = ?";
        java.util.List<FileRecord> records = new java.util.ArrayList<>();

        try (Connection conn = DatabaseManager.getConnection(dbUrl);
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setInt(1, scanId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    records.add(new FileRecord(
                            rs.getString("file_path"),
                            rs.getLong("size_bytes"),
                            rs.getString("sha256"),
                            java.time.Instant.parse(rs.getString("created_at")),
                            java.time.Instant.parse(rs.getString("modified_at")),
                            java.time.Instant.parse(rs.getString("accessed_at"))
                    ));
                }
            }
        }
        return records;
    }

    /**
     * Loads the flag reason for each file in a scan, path -> reason, for files that were flagged.
     */
    public Map<String, String> getScanFlags(int scanId) throws SQLException {
        String sql = "SELECT file_path, flag_reason FROM file_records WHERE scan_id = ? AND flagged = 1";
        Map<String, String> flags = new java.util.HashMap<>();

        try (Connection conn = DatabaseManager.getConnection(dbUrl);
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setInt(1, scanId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    flags.put(rs.getString("file_path"), rs.getString("flag_reason"));
                }
            }
        }
        return flags;
    }
}