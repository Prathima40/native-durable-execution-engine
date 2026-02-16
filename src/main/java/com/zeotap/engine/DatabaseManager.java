package com.zeotap.engine;

import java.sql.*;

public class DatabaseManager {

    private static final String DB_URL = "jdbc:sqlite:workflow.db";

    public static Connection getConnection() throws Exception {
        Connection conn = DriverManager.getConnection(DB_URL);
        conn.createStatement().execute("PRAGMA busy_timeout = 5000;");
        return conn;
    }

    public static void initialize() throws Exception {
        try (Connection conn = getConnection();
             Statement stmt = conn.createStatement()) {

            stmt.execute("""
                CREATE TABLE IF NOT EXISTS steps (
                    workflow_id TEXT,
                    step_key TEXT,
                    status TEXT,
                    output TEXT,
                    PRIMARY KEY(workflow_id, step_key)
                );
            """);

            stmt.execute("""
                CREATE TABLE IF NOT EXISTS workflow_meta (
                    workflow_id TEXT PRIMARY KEY,
                    sequence INTEGER
                );
            """);
        }
    }
}
