package com.forensics.tool.dao;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;

public class ScanHistoryDAO {

    public static class ScanSummary {
        public final int scanId;
        public final String scanTime;
        public final int filesScanned, filesModified, filesNew, filesDeleted, filesFlagged;

        public ScanSummary(int scanId, String scanTime, int filesScanned,
                            int filesModified, int filesNew, int filesDeleted, int filesFlagged) {
            this.scanId = scanId;
            this.scanTime = scanTime;
            this.filesScanned = filesScanned;
            this.filesModified = filesModified;
            this.filesNew = filesNew;
            this.filesDeleted = filesDeleted;
            this.filesFlagged = filesFlagged;
        }

        @Override
        public String toString() {
            return "Scan#" + scanId + " at " + scanTime + " - scanned=" + filesScanned
                    + " modified=" + filesModified + " new=" + filesNew
                    + " deleted=" + filesDeleted + " flagged=" + filesFlagged;
        }
    }

    /**
     * Logs one scan's summary counts and returns the generated scan_id,
     * which FileRecordDAO uses to tag that scan's file_records rows.
     */
    public int logScan(int caseId, int filesScanned, int filesModified,
                        int filesNew, int filesDeleted, int filesFlagged) throws SQLException {
        String sql = """
                INSERT INTO scan_history
                    (case_id, files_scanned, files_modified, files_new, files_deleted, files_flagged)
                VALUES (?, ?, ?, ?, ?, ?)
                """;

        try (Connection conn = DatabaseManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {

            ps.setInt(1, caseId);
            ps.setInt(2, filesScanned);
            ps.setInt(3, filesModified);
            ps.setInt(4, filesNew);
            ps.setInt(5, filesDeleted);
            ps.setInt(6, filesFlagged);
            ps.executeUpdate();

            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (keys.next()) {
                    return keys.getInt(1);
                }
                throw new SQLException("Scan was logged but no scan_id was returned");
            }
        }
    }

    public List<ScanSummary> getHistory(int caseId) throws SQLException {
        String sql = "SELECT * FROM scan_history WHERE case_id = ? ORDER BY scan_id DESC";
        List<ScanSummary> history = new ArrayList<>();

        try (Connection conn = DatabaseManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setInt(1, caseId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    history.add(new ScanSummary(
                            rs.getInt("scan_id"),
                            rs.getString("scan_time"),
                            rs.getInt("files_scanned"),
                            rs.getInt("files_modified"),
                            rs.getInt("files_new"),
                            rs.getInt("files_deleted"),
                            rs.getInt("files_flagged")
                    ));
                }
            }
        }
        return history;
    }

        public ScanSummary getScan(int scanId) throws SQLException {
        String sql = "SELECT * FROM scan_history WHERE scan_id = ?";

        try (Connection conn = DatabaseManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setInt(1, scanId);
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) {
                    throw new SQLException("No scan found with ID " + scanId);
                }
                return new ScanSummary(
                        rs.getInt("scan_id"),
                        rs.getString("scan_time"),
                        rs.getInt("files_scanned"),
                        rs.getInt("files_modified"),
                        rs.getInt("files_new"),
                        rs.getInt("files_deleted"),
                        rs.getInt("files_flagged")
                );
            }
        }
    }
}