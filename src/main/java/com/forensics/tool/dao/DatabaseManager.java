package com.forensics.tool.dao;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.sql.Statement;

/**
 * Opens connections to the SQLite database file and creates the schema on first run.
 * The file forensic_toolkit.db is created in the working directory.
 */
public class DatabaseManager {

    static final String DB_URL = "jdbc:sqlite:forensic_toolkit.db";

    public static Connection getConnection() throws SQLException {
        return getConnection(DB_URL);
    }

    static Connection getConnection(String dbUrl) throws SQLException {
        Connection conn = DriverManager.getConnection(dbUrl);
        try (Statement st = conn.createStatement()) {
            // SQLite ignores foreign keys unless this is switched on per connection
            st.execute("PRAGMA foreign_keys = ON");
        }
        return conn;
    }

    public static void initSchema() throws SQLException {
        try (Connection conn = getConnection()) {
            initSchema(conn);
        }
    }

    static void initSchema(Connection conn) throws SQLException {
        try (Statement st = conn.createStatement()) {

            st.execute("""
                    CREATE TABLE IF NOT EXISTS users (
                        user_id INTEGER PRIMARY KEY AUTOINCREMENT,
                        username TEXT NOT NULL UNIQUE,
                        password_hash TEXT NOT NULL,
                        salt TEXT NOT NULL,
                        created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
                    )
                    """);

            st.execute("""
                    CREATE TABLE IF NOT EXISTS cases (
                        case_id INTEGER PRIMARY KEY AUTOINCREMENT,
                        case_name TEXT NOT NULL,
                        folder_path TEXT NOT NULL,
                        investigator TEXT,
                        created_by_user_id INTEGER REFERENCES users(user_id),
                        created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
                    )
                    """);

            st.execute("""
                    CREATE TABLE IF NOT EXISTS scan_history (
                        scan_id INTEGER PRIMARY KEY AUTOINCREMENT,
                        case_id INTEGER NOT NULL REFERENCES cases(case_id),
                        scan_time TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
                        files_scanned INTEGER,
                        files_modified INTEGER,
                        files_new INTEGER,
                        files_deleted INTEGER,
                        files_flagged INTEGER
                    )
                    """);

            st.execute("""
                    CREATE TABLE IF NOT EXISTS file_records (
                        record_id INTEGER PRIMARY KEY AUTOINCREMENT,
                        case_id INTEGER NOT NULL REFERENCES cases(case_id),
                        scan_id INTEGER REFERENCES scan_history(scan_id),
                        file_path TEXT NOT NULL,
                        size_bytes INTEGER,
                        sha256 TEXT,
                        md5 TEXT,
                        created_at TIMESTAMP,
                        modified_at TIMESTAMP,
                        accessed_at TIMESTAMP,
                        flagged BOOLEAN DEFAULT 0,
                        flag_reason TEXT
                    )
                    """);

            st.execute("""
                    CREATE TABLE IF NOT EXISTS scan_entries (
                        scan_id INTEGER NOT NULL REFERENCES scan_history(scan_id) ON DELETE CASCADE,
                        file_path TEXT NOT NULL,
                        change_type TEXT NOT NULL CHECK (change_type IN
                            ('MODIFIED', 'NEW', 'DELETED', 'UNCHANGED', 'SKIPPED')),
                        skip_reason TEXT,
                        size_bytes INTEGER,
                        sha256 TEXT,
                        PRIMARY KEY (scan_id, file_path),
                        CHECK (change_type != 'SKIPPED' OR skip_reason IS NOT NULL)
                    )
                    """);

            st.execute("""
                    CREATE TABLE IF NOT EXISTS audit_log (
                        log_id INTEGER PRIMARY KEY AUTOINCREMENT,
                        user_id INTEGER NOT NULL REFERENCES users(user_id),
                        case_id INTEGER REFERENCES cases(case_id) ON DELETE SET NULL,
                        action TEXT NOT NULL,
                        details TEXT,
                        logged_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
                    )
                    """);

            st.execute("""
                    CREATE INDEX IF NOT EXISTS idx_records_case_scan
                    ON file_records(case_id, scan_id)
                    """);
        }
    }
}