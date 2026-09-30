package com.forensics.tool.dao;

import java.sql.*;

public class AuditLogDAO {

    public void log(int userId, Integer caseId, String action, String details) throws SQLException {
        String sql = "INSERT INTO audit_log (user_id, case_id, action, details) VALUES (?, ?, ?, ?)";
        try (Connection conn = DatabaseManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, userId);
            if (caseId != null) ps.setInt(2, caseId); else ps.setNull(2, Types.INTEGER);
            ps.setString(3, action);
            ps.setString(4, details);
            ps.executeUpdate();
        }
    }
}