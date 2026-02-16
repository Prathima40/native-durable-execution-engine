package com.zeotap.engine;

import com.fasterxml.jackson.databind.ObjectMapper;

import java.sql.*;
import java.util.concurrent.atomic.AtomicInteger;

public class DurableContext {

    private final String workflowId;
    private final AtomicInteger sequence;
    private final ObjectMapper mapper = new ObjectMapper();

    public DurableContext(String workflowId) throws Exception {
        this.workflowId = workflowId;

        try (Connection conn = DatabaseManager.getConnection()) {
            int lastSeq = loadSequence(conn);
            this.sequence = new AtomicInteger(lastSeq);
        }
    }

    private int loadSequence(Connection conn) throws Exception {
        String sql = "SELECT sequence FROM workflow_meta WHERE workflow_id=?";
        PreparedStatement stmt = conn.prepareStatement(sql);
        stmt.setString(1, workflowId);
        ResultSet rs = stmt.executeQuery();
        if (rs.next()) return rs.getInt("sequence");
        return 0;
    }

    private void updateSequence(Connection conn, int seq) throws Exception {
        String upsert = """
            INSERT INTO workflow_meta(workflow_id, sequence)
            VALUES(?,?)
            ON CONFLICT(workflow_id) DO UPDATE SET sequence=excluded.sequence
        """;
        PreparedStatement stmt = conn.prepareStatement(upsert);
        stmt.setString(1, workflowId);
        stmt.setInt(2, seq);
        stmt.executeUpdate();
    }

    public synchronized <T> T step(Class<T> clazz, StepFunction<T> fn) throws Exception {

        StackTraceElement element = Thread.currentThread().getStackTrace()[3];
        String stepKey = element.getClassName() + ":" + element.getLineNumber();


        try (Connection conn = DatabaseManager.getConnection()) {

            conn.setAutoCommit(false);

            // Check existing
            String check = "SELECT status, output FROM steps WHERE workflow_id=? AND step_key=?";
            PreparedStatement checkStmt = conn.prepareStatement(check);
            checkStmt.setString(1, workflowId);
            checkStmt.setString(2, stepKey);

            ResultSet rs = checkStmt.executeQuery();
            if (rs.next()) {
                if ("COMPLETED".equals(rs.getString("status"))) {
                    T value = mapper.readValue(rs.getString("output"), clazz);
                    conn.commit();
                    return value;
                }
            }

            // Insert IN_PROGRESS
            String insert = """
                INSERT OR REPLACE INTO steps(workflow_id, step_key, status)
                VALUES(?,?,?)
            """;
            PreparedStatement insertStmt = conn.prepareStatement(insert);
            insertStmt.setString(1, workflowId);
            insertStmt.setString(2, stepKey);
            insertStmt.setString(3, StepStatus.IN_PROGRESS.name());
            insertStmt.executeUpdate();
            conn.commit();

            // Execute
            T result = fn.execute();

            conn.setAutoCommit(false);

            // Update COMPLETED
            String update = """
                UPDATE steps SET status=?, output=? 
                WHERE workflow_id=? AND step_key=?
            """;
            PreparedStatement updateStmt = conn.prepareStatement(update);
            updateStmt.setString(1, StepStatus.COMPLETED.name());
            updateStmt.setString(2, mapper.writeValueAsString(result));
            updateStmt.setString(3, workflowId);
            updateStmt.setString(4, stepKey);
            updateStmt.executeUpdate();

            updateSequence(conn, sequence.get());

            conn.commit();

            return result;
        }
    }
}
