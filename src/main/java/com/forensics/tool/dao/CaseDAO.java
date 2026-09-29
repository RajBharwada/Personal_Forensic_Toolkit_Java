package com.forensics.tool.dao;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;

import com.forensics.tool.exception.InvalidCaseException;
import com.forensics.tool.model.Case;

public class CaseDAO {

    public int createCase(String name, String folderPath, String investigator) throws SQLException {
        String sql = "INSERT INTO cases (case_name, folder_path, investigator) VALUES (?, ?, ?)";

        try (Connection conn = DatabaseManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {

            ps.setString(1, name);
            ps.setString(2, folderPath);
            ps.setString(3, investigator);
            ps.executeUpdate();

            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (keys.next()) {
                    return keys.getInt(1);
                }
                throw new SQLException("Case was inserted but no ID was returned");
            }
        }
    }

    public Case getCase(int caseId) throws SQLException, InvalidCaseException {
        String sql = "SELECT * FROM cases WHERE case_id = ?";

        try (Connection conn = DatabaseManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setInt(1, caseId);
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) {
                    throw new InvalidCaseException("No case found with ID " + caseId);
                }
                return mapRow(rs);
            }
        }
    }

    public List<Case> listCases() throws SQLException {
        String sql = "SELECT * FROM cases ORDER BY case_id DESC";
        List<Case> cases = new ArrayList<>();

        try (Connection conn = DatabaseManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {

            while (rs.next()) {
                cases.add(mapRow(rs));
            }
        }
        return cases;
    }

    private Case mapRow(ResultSet rs) throws SQLException {
        return new Case(
                rs.getInt("case_id"),
                rs.getString("case_name"),
                rs.getString("folder_path"),
                rs.getString("investigator"),
                rs.getString("created_at")
        );
    }
}